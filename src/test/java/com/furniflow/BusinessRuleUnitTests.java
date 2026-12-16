package com.furniflow;

import com.furniflow.entity.*;
import com.furniflow.dto.CompleteSalesOrderRequest;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Fast database-independent backend unit tests; run with -Dtest=BusinessRuleUnitTests. */
@ExtendWith(MockitoExtension.class)
class BusinessRuleUnitTests {
    @Mock OrderProductRepository orderProducts;
    @Mock OrderRepository orders;
    @Mock ProductRepository products;
    @Mock InvoiceRepository invoices;
    @Mock CustomerRepository customers;
    @Mock QuotationRepository quotations;
    @Mock QualityCheckRepository inspections;
    @Mock JobRepository jobsForQuality;
    @Mock ProductionStageRepository stages;
    @Mock QualityReworkRepository reworks;
    @Mock FinishedGoodsReceiptRepository receipts;
    @Mock ProductStockMovementRepository productMovements;
    @Mock StockMovementRepository materialMovements;
    @Mock MaterialRepository materials;
    @Mock WorkOrderItemRepository workItems;
    @Mock ShowroomRepository showrooms;


    @BeforeEach
    void noAuthenticationLeak() { SecurityContextHolder.clearContext(); }

    private Order pendingOrder(String status) {
        var order = new Order(); order.setOrderId(6L); order.setStatus(status);
        return order;
    }

    @Test
    void confirmedOrderCannotHaveItsPriceChanged() {
        var existing = new OrderProduct(); existing.setOrderProductId(9L);
        existing.setOrder(pendingOrder("IN_PRODUCTION"));
        when(orderProducts.findById(9L)).thenReturn(Optional.of(existing));
        when(orders.findByIdForUpdate(6L)).thenReturn(Optional.of(existing.getOrder()));
        var update = new OrderProduct(); update.setUnitPrice(BigDecimal.ONE);
        var service = new OrderProductServiceImpl(orderProducts, orders, products, invoices);
        assertThrows(IllegalArgumentException.class, () -> service.updateOrderProduct(9L, update));
        verify(orderProducts, never()).save(any());
    }

    @Test
    void invoicedPendingOrderCannotBeModified() {
        var existing = new OrderProduct(); existing.setOrderProductId(9L);
        existing.setOrder(pendingOrder("PENDING"));
        when(orderProducts.findById(9L)).thenReturn(Optional.of(existing));
        when(orders.findByIdForUpdate(6L)).thenReturn(Optional.of(existing.getOrder()));
        when(invoices.existsByOrder_OrderId(6L)).thenReturn(true);
        var service = new OrderProductServiceImpl(orderProducts, orders, products, invoices);
        assertThrows(IllegalArgumentException.class, () -> service.deleteOrderProduct(9L));
        verify(orderProducts, never()).delete(any());
    }

    @Test
    void editQuotationKeepsOriginalCustomer() {
        var saved = new Quotation(); saved.setQuotationId(8L);
        saved.setQuotationDate(LocalDate.of(2026, 12, 2));
        saved.setValidUntil(LocalDate.of(2026, 12, 16));
        saved.setEstimatedPrice(BigDecimal.valueOf(65000));
        saved.setStatus("DRAFT");
        var customer = new Customer(); customer.setCustomerId(7L);
        saved.setCustomer(customer);
        when(quotations.findByIdForUpdate(8L)).thenReturn(Optional.of(saved));
        when(quotations.save(any())).thenAnswer(inv -> inv.getArgument(0));
        var patch = new Quotation(); patch.setStatus("PENDING");
        var service = new QuotationServiceImpl(quotations, customers, products);
        var result = service.updateQuotation(8L, patch);
        assertEquals(7L, result.getCustomer().getCustomerId());
        assertEquals("PENDING", result.getStatus());
    }

    @Test
    void salesStaffCannotApproveQuotation() {
        var saved = new Quotation(); saved.setQuotationId(8L);
        saved.setQuotationDate(LocalDate.of(2026, 12, 2));
        saved.setValidUntil(LocalDate.of(2026, 12, 16));
        saved.setEstimatedPrice(BigDecimal.valueOf(65000));
        saved.setStatus("DRAFT");
        when(quotations.findByIdForUpdate(8L)).thenReturn(Optional.of(saved));
        var patch = new Quotation(); patch.setStatus("APPROVED");
        var service = new QuotationServiceImpl(quotations, customers, products);
        assertThrows(AccessDeniedException.class, () -> service.updateQuotation(8L, patch));
        verify(quotations, never()).save(any());
    }

    @Test
    void approvedQuotationCannotBeDeleted() {
        var saved = new Quotation(); saved.setQuotationId(3L); saved.setStatus("APPROVED");
        when(quotations.findByIdForUpdate(3L)).thenReturn(Optional.of(saved));
        var service = new QuotationServiceImpl(quotations, customers, products);
        assertThrows(IllegalArgumentException.class, () -> service.deleteQuotation(3L));
        verify(quotations, never()).delete(any());
    }

    @Test
    void repeatedInspectionIsRejectedByBackend() {
        var item = new WorkOrderItem(); item.setWorkOrderItemId(12L);
        var job = new Job(); job.setWorkOrderItem(item);
        var stage = new ProductionStage(); stage.setStageId(10L); stage.setStatus("COMPLETED"); stage.setJob(job);
        when(stages.findById(10L)).thenReturn(Optional.of(stage));
        when(workItems.findByIdForQualityHandoff(12L)).thenReturn(Optional.of(item));
        when(stages.findByIdForInspection(10L)).thenReturn(Optional.of(stage));
        when(inspections.findByProductionStage_StageId(10L)).thenReturn(java.util.List.of(new QualityCheck()));
        var quality = new QualityCheck(); quality.setResult("PASSED"); quality.setCheckDate(LocalDate.now());
        var service = new QualityCheckServiceImpl(inspections, stages, reworks, receipts,jobsForQuality,workItems);
        assertThrows(IllegalArgumentException.class, () -> service.createQualityCheck(10L, quality));
        verify(inspections, never()).save(any());
    }

    @Test
    void finishedStockCannotGoNegative() {
        var product = new Product(); product.setProductId(2L); product.setStockQuantity(1);
        when(products.findByIdForUpdate(2L)).thenReturn(Optional.of(product));
        var movement = new ProductStockMovement();
        movement.setMovementType("STOCK_OUT"); movement.setQuantity(2);
        var service = new ProductStockMovementServiceImpl(productMovements, products, mock(LocationBalanceRepository.class), mock(StockReservationRepository.class));
        assertThrows(IllegalArgumentException.class, () -> service.createStockMovement(2L, movement));
        verify(productMovements, never()).save(any());
    }

    @Test
    void completeSalesOrderRejectsEmptyFurnitureLines() {
        var service = new CompleteSalesOrderService(orders, orderProducts, products, customers, showrooms, quotations);
        var request = new CompleteSalesOrderRequest(7L, 1L, null,
                LocalDate.now(), LocalDate.now().plusDays(7), "STANDARD", java.util.List.of());
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        verify(orders, never()).saveAndFlush(any());
    }

    @Test
    void completeSalesOrderCalculatesTotalFromItems() {
        var customer = new Customer(); customer.setCustomerId(7L);
        var showroom = new Showroom(); showroom.setShowroomId(1L);
        var product = new Product(); product.setProductId(12L);
        product.setProductName("Test Side Table");
        product.setStandardPrice(BigDecimal.valueOf(12500));
        when(customers.findById(7L)).thenReturn(Optional.of(customer));
        when(showrooms.findById(1L)).thenReturn(Optional.of(showroom));
        when(products.findById(12L)).thenReturn(Optional.of(product));
        when(orders.saveAndFlush(any())).thenAnswer(inv -> {
            Order order = inv.getArgument(0); order.setOrderId(11L); return order;
        });
        when(orderProducts.save(any())).thenAnswer(inv -> {
            OrderProduct line = inv.getArgument(0); line.setOrderProductId(12L); return line;
        });
        var service = new CompleteSalesOrderService(orders, orderProducts, products, customers, showrooms, quotations);
        var request = new CompleteSalesOrderRequest(7L, 1L, null,
                LocalDate.now(), LocalDate.now().plusDays(7), "STANDARD",
                java.util.List.of(new CompleteSalesOrderRequest.Item(12L, 3, BigDecimal.valueOf(12500), null)));
        var result = service.create(request);
        assertEquals(0, BigDecimal.valueOf(37500).compareTo(result.totalAmount()));
        assertEquals(1, result.items().size());
    }
}
