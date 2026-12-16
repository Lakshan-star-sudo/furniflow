package com.furniflow;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Stage08InventoryTests {
 @Mock ProductRepository products; @Mock LocationBalanceRepository balances; @Mock StockReservationRepository reservations;
 @Mock InventoryEventRepository events; @Mock ShowroomRepository showrooms; @Mock WarehouseRepository warehouses;
 @Mock OrderRepository orders; @Mock OrderProductRepository lines; @Mock OrderLifecycleService lifecycle;
 @Mock ProductStockMovementService movements; @Mock InvoiceRepository invoices; @Mock DeliveryRepository deliveries; @Mock WorkOrderRepository works;
 @Mock ProductStockMovementRepository ledger;
 private Product product; private Showroom showroom;
 private LocationInventoryService service(){return new LocationInventoryService(products,balances,reservations,events,showrooms,warehouses,orders,lines,lifecycle,movements,invoices,deliveries,works);}
 @BeforeEach void setup(){product=new Product();product.setProductId(2L);product.setProductName("Chair");product.setProductType(ProductType.RESALE);product.setStockQuantity(10);showroom=new Showroom();showroom.setShowroomId(1L);showroom.setStatus("ACTIVE");}
 private Order order(long id){var o=new Order();o.setOrderId(id);o.setStatus("CONFIRMED");o.setShowroom(showroom);return o;}
 private OrderProduct line(Order o,int n){var l=new OrderProduct();l.setOrder(o);l.setProduct(product);l.setQuantity(n);return l;}
 private LocationBalance balance(int n){var b=new LocationBalance();b.product=product;b.locationKey="SHOWROOM:1";b.quantity=n;return b;}
 private StockReservation reservation(Order o,int n,String loc){var r=new StockReservation();r.order=o;r.product=product;r.quantity=n;r.locationKey=loc;r.status="ACTIVE";return r;}
 private void lock(){when(products.findByIdForUpdate(2L)).thenReturn(Optional.of(product));}
 private void active(){when(showrooms.findByIdForUpdate(1L)).thenReturn(Optional.of(showroom));}
 private void ready(Order o,int n){when(lifecycle.lock(o.getOrderId())).thenReturn(o);var rows=List.of(line(o,n));when(lines.findByOrderOrderId(o.getOrderId())).thenReturn(rows);when(lifecycle.manufacturingReady(o,rows)).thenReturn(true);}
 @Test void allocationDoesNotChangeGlobalStock(){lock();active();service().transfer(2L,"UNALLOCATED","SHOWROOM:1",4,"Counted physically");assertEquals(10,product.getStockQuantity());verify(balances).saveAndFlush(argThat(b->b.quantity==4&&b.locationKey.equals("SHOWROOM:1")));verifyNoInteractions(movements);}
 @Test void cannotTransferReservedUnallocatedStock(){lock();active();when(reservations.findByProduct_ProductIdAndStatus(2L,"ACTIVE")).thenReturn(List.of(reservation(order(1),8,"UNALLOCATED")));assertThrows(IllegalArgumentException.class,()->service().transfer(2L,"UNALLOCATED","SHOWROOM:1",3,null));verify(balances,never()).saveAndFlush(any());}
 @Test void automaticReservationForAvailableResale(){var o=order(3);lock();active();when(lines.findByOrderOrderId(3L)).thenReturn(List.of(line(o,4)));when(balances.findByProduct_ProductIdAndLocationKey(2L,"SHOWROOM:1")).thenReturn(Optional.of(balance(5)));service().reserveAvailableResale(o);verify(reservations).saveAndFlush(argThat(r->r.quantity==4&&r.order==o&&"ACTIVE".equals(r.status)));verifyNoInteractions(movements);}
 @Test void secondOrderCannotReserveAnotherCustomersStock(){var o=order(4);ready(o,4);active();lock();when(balances.findByProduct_ProductIdAndLocationKey(2L,"SHOWROOM:1")).thenReturn(Optional.of(balance(5)));when(reservations.findByProduct_ProductIdAndStatus(2L,"ACTIVE")).thenReturn(List.of(reservation(order(3),4,"SHOWROOM:1")));assertThrows(IllegalArgumentException.class,()->service().reserve(4L));verify(reservations,never()).saveAndFlush(any());}
 @Test void receiptEarmarksNewlyMadeFurniture(){var o=order(5);lock();service().reserveReceipt(o,2L,3);verify(reservations).saveAndFlush(argThat(r->r.order==o&&r.quantity==3&&"UNALLOCATED".equals(r.locationKey)));}
 @Test void fulfillmentRequiresReservation(){var o=order(4);active();lock();assertThrows(IllegalArgumentException.class,()->service().consume(o,Map.of(2L,2),"Test"));verifyNoInteractions(movements);}
 @Test void fulfillmentConsumesLocationAndReservationExactlyOnce(){var o=order(3);active();lock();var b=balance(5);var r=reservation(o,2,"SHOWROOM:1");when(balances.findByProduct_ProductIdAndLocationKey(2L,"SHOWROOM:1")).thenReturn(Optional.of(b));when(reservations.findByOrder_OrderIdAndProduct_ProductId(3L,2L)).thenReturn(Optional.of(r));when(reservations.findByProduct_ProductIdAndStatus(2L,"ACTIVE")).thenReturn(List.of(r));service().consume(o,Map.of(2L,2),"Collection");assertEquals(3,b.quantity);assertEquals("CONSUMED",r.status);assertThrows(IllegalArgumentException.class,()->service().consume(o,Map.of(2L,2),"Again"));verify(movements,times(1)).createStockMovement(eq(2L),argThat(m->m.getQuantity()==2&&"STOCK_OUT".equals(m.getMovementType())));}
 @Test void genericLedgerCannotUseAllocatedOrReservedStock(){lock();when(balances.findByProduct_ProductId(2L)).thenReturn(List.of(balance(6)));when(reservations.findByProduct_ProductIdAndStatus(2L,"ACTIVE")).thenReturn(List.of(reservation(order(5),2,"UNALLOCATED")));var m=new ProductStockMovement();m.setMovementType("STOCK_OUT");m.setQuantity(3);var s=new ProductStockMovementServiceImpl(ledger,products,balances,reservations);assertThrows(IllegalArgumentException.class,()->s.createStockMovement(2L,m));assertEquals(10,product.getStockQuantity());verifyNoInteractions(ledger);}
 @Test void cancellationReleasesReservationWithoutStockMovement(){var o=order(3);var r=reservation(o,2,"SHOWROOM:1");when(lifecycle.lock(3L)).thenReturn(o);when(reservations.findByOrder_OrderId(3L)).thenReturn(List.of(r));lock();service().cancel(3L);assertEquals("CANCELLED",o.getStatus());assertEquals("RELEASED",r.status);verifyNoInteractions(movements);}
}
