package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Optional;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Database-independent tests for cross-module dispatch/finished-stock rules. */
@ExtendWith(MockitoExtension.class)
class DeliveryStockIntegrationUnitTests {
    @Mock DeliveryRepository deliveries;
    @Mock OrderRepository orders;
    @Mock UserRepository users;
    @Mock OrderProductRepository orderLines;
    @Mock ProductStockMovementService stock;
    @Mock OrderLifecycleService lifecycle;
    @Mock LocationInventoryService inventory;

    private DeliveryServiceImpl service() {
        return new DeliveryServiceImpl(deliveries, orders, users, orderLines, stock, lifecycle, inventory);
    }

    private Delivery pendingDelivery() {
        var order = new Order(); order.setOrderId(7L); order.setStatus("CONFIRMED");
        var delivery = new Delivery(); delivery.setDeliveryId(7L);
        delivery.setOrder(order); delivery.setStatus("PENDING");
        var driver = new User(); driver.setUserId(10L);
        driver.setEmail("driver@example.com"); driver.setRole(Role.DELIVERY_DRIVER); driver.setStatus("ACTIVE");
        delivery.setDriver(driver);
        return delivery;
    }

    private void allowDriver(Delivery delivery) {
        when(deliveries.findByIdForUpdate(7L)).thenReturn(Optional.of(delivery));
        when(users.findByEmail("driver@example.com")).thenReturn(Optional.of(delivery.getDriver()));
        when(lifecycle.lock(7L)).thenReturn(delivery.getOrder());
        when(deliveries.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void dispatchDeductsEachProductOnceAndMarksIssued() {
        Delivery delivery = pendingDelivery();
        allowDriver(delivery);
        Product table = new Product(); table.setProductId(31L);
        OrderProduct line = new OrderProduct(); line.setProduct(table); line.setQuantity(10);
        when(orderLines.findByOrderOrderId(7L)).thenReturn(List.of(line));
        service().updateMyDeliveryStatus(7L, "driver@example.com", "IN_TRANSIT");
        assertEquals("IN_TRANSIT", delivery.getStatus());
        assertTrue(delivery.isStockIssued());
        verify(inventory,times(1)).consume(eq(delivery.getOrder()),eq(java.util.Map.of(31L,10)),anyString());
        service().updateMyDeliveryStatus(7L, "driver@example.com", "DELIVERED");
        verify(inventory,times(1)).consume(eq(delivery.getOrder()),eq(java.util.Map.of(31L,10)),anyString());
        verify(lifecycle,times(2)).afterDelivery(eq(delivery.getOrder()),eq(delivery));
    }

    @Test
    void mobileHandoverRecordsProofOnlyOnceWithoutStockReissue() {
        Delivery delivery = pendingDelivery();
        delivery.setStatus("IN_TRANSIT");delivery.setStockIssued(true);
        delivery.recordLocation(7.2,79.8,10,100,101);
        allowDriver(delivery);
        service().updateMyDeliveryStatus(7L,"driver@example.com","DELIVERED","  Receiver  ","All furniture received");
        assertEquals("DELIVERED",delivery.getStatus());assertEquals("Receiver",delivery.getProofRecipient());
        assertEquals("All furniture received",delivery.getProofNotes());assertNotNull(delivery.getDeliveredAt());
        assertEquals("driver@example.com",delivery.getDeliveredBy());assertNull(delivery.getTrackingLatitude());
        service().updateMyDeliveryStatus(7L,"driver@example.com","DELIVERED","Other","Replacement");
        assertEquals("Receiver",delivery.getProofRecipient());verifyNoInteractions(inventory);
    }

    @Test
    void signedHandoverIsSavedAndCannotBeReplacedOnRetry() throws Exception {
        Delivery delivery=pendingDelivery();delivery.setStatus("IN_TRANSIT");delivery.setStockIssued(true);
        allowDriver(delivery);
        String signature=DeliverySignatureTests.image(600,220,true);
        service().updateMyDeliveryStatus(7L,"driver@example.com","DELIVERED","Receiver","",signature);
        assertTrue(delivery.hasProofSignature());String saved=delivery.getProofSignaturePng();
        assertEquals("DELIVERED",delivery.getStatus());
        service().updateMyDeliveryStatus(7L,"driver@example.com","DELIVERED","Another person",null,null);
        assertEquals(saved,delivery.getProofSignaturePng());assertEquals("Receiver",delivery.getProofRecipient());verifyNoInteractions(inventory);
    }

    @Test
    void invalidSignatureDoesNotCompleteOrDeductStock() {
        Delivery delivery=pendingDelivery();delivery.setStatus("IN_TRANSIT");delivery.setStockIssued(true);
        when(deliveries.findByIdForUpdate(7L)).thenReturn(Optional.of(delivery));
        when(users.findByEmail("driver@example.com")).thenReturn(Optional.of(delivery.getDriver()));
        assertThrows(IllegalArgumentException.class,()->service().updateMyDeliveryStatus(7L,"driver@example.com","DELIVERED",null,null,"invalid"));
        assertEquals("IN_TRANSIT",delivery.getStatus());assertFalse(delivery.hasProofSignature());verifyNoInteractions(inventory,lifecycle);verify(deliveries,never()).save(any());
    }

    @Test
    void signatureCannotBeAttachedToDispatch() {
        Delivery delivery=pendingDelivery();
        when(deliveries.findByIdForUpdate(7L)).thenReturn(Optional.of(delivery));
        when(users.findByEmail("driver@example.com")).thenReturn(Optional.of(delivery.getDriver()));
        assertThrows(IllegalArgumentException.class,()->service().updateMyDeliveryStatus(7L,"driver@example.com","IN_TRANSIT",null,null,"invalid"));
        assertEquals("PENDING",delivery.getStatus());assertFalse(delivery.hasProofSignature());verifyNoInteractions(inventory,lifecycle);verify(deliveries,never()).save(any());
    }

    @Test
    void dispatchWithoutOrderItemsIsRejected() {
        Delivery delivery = pendingDelivery();
        when(deliveries.findByIdForUpdate(7L)).thenReturn(Optional.of(delivery));
        when(users.findByEmail("driver@example.com")).thenReturn(Optional.of(delivery.getDriver()));
        when(lifecycle.lock(7L)).thenReturn(delivery.getOrder());
        when(orderLines.findByOrderOrderId(7L)).thenReturn(List.of());
        assertThrows(IllegalArgumentException.class,
                () -> service().updateMyDeliveryStatus(7L, "driver@example.com", "IN_TRANSIT"));
        verifyNoInteractions(inventory);
        assertFalse(delivery.isStockIssued());
    }

    @Test
    void stockFailureDoesNotMarkDispatchComplete() {
        Delivery delivery = pendingDelivery();
        when(deliveries.findByIdForUpdate(7L)).thenReturn(Optional.of(delivery));
        when(users.findByEmail("driver@example.com")).thenReturn(Optional.of(delivery.getDriver()));
        when(lifecycle.lock(7L)).thenReturn(delivery.getOrder());
        Product table = new Product(); table.setProductId(31L);
        OrderProduct line = new OrderProduct(); line.setProduct(table); line.setQuantity(10);
        when(orderLines.findByOrderOrderId(7L)).thenReturn(List.of(line));
        doThrow(new IllegalArgumentException("Insufficient reserved stock")).when(inventory).consume(eq(delivery.getOrder()),eq(java.util.Map.of(31L,10)),anyString());
        assertThrows(IllegalArgumentException.class,
                () -> service().updateMyDeliveryStatus(7L, "driver@example.com", "IN_TRANSIT"));
        assertEquals("PENDING", delivery.getStatus());
        assertFalse(delivery.isStockIssued());
        verify(deliveries, never()).save(any());
    }

    @Test
    void cannotCreateSecondDeliveryForSameOrder() {
        Order order = new Order(); order.setOrderId(7L); order.setStatus("CONFIRMED");
        when(lifecycle.lock(7L)).thenReturn(order);
        when(deliveries.existsByOrder_OrderId(7L)).thenReturn(true);
        Delivery request = new Delivery();
        request.setDeliveryDate(LocalDate.now().plusDays(1));
        request.setDeliveryAddress("Negombo, Sri Lanka");
        assertThrows(IllegalArgumentException.class, () -> service().createDelivery(7L, request));
        verify(deliveries, never()).save(any());
    }
}
