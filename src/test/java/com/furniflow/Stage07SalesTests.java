package com.furniflow;

import com.furniflow.dto.CompleteSalesOrderRequest;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class Stage07SalesTests {
    @Mock OrderRepository orders; @Mock OrderProductRepository lines; @Mock ProductRepository products;
    @Mock CustomerRepository customers; @Mock ShowroomRepository showrooms; @Mock QuotationRepository quotes;
    @Mock DeliveryRepository deliveries; @Mock OrderLifecycleService lifecycle;
    @Mock ProductStockMovementService movements; @Mock InvoiceRepository invoices;
    @Mock InvoiceService invoiceService; @Mock PaymentService payments;
    @Mock UserRepository users; @Mock LocationInventoryService inventory;
    private BigDecimal bd(String v){return new BigDecimal(v);}
    private SalesFulfillmentService fulfillment(){return new SalesFulfillmentService(orders,lines,deliveries,lifecycle,movements,invoices,invoiceService,payments,inventory);}
    private CompleteSalesOrderService sales(){return new CompleteSalesOrderService(orders,lines,products,customers,showrooms,quotes);}
    private Customer customer(){var c=new Customer();c.setCustomerId(1L);c.setName("Customer");return c;}
    private Showroom showroom(){var s=new Showroom();s.setShowroomId(1L);return s;}
    private Product product(){var p=new Product();p.setProductId(2L);p.setProductName("Chair");p.setStandardPrice(bd("10000"));p.setProductType(ProductType.RESALE);return p;}
    private Quotation quote(){var q=new Quotation();q.setQuotationId(3L);q.setCustomer(customer());q.setStatus("APPROVED");q.setValidUntil(LocalDate.now().plusDays(10));q.setFulfillmentMethod("DELIVERY");q.setDeliveryCharge(bd("500"));q.setEstimatedPrice(bd("20500"));var l=new QuotationLine();l.setProductId(2L);l.setQuantity(2);l.setUnitPrice(bd("10000"));l.setCustomDetails("Natural finish");q.setLines(List.of(l));return q;}
    private CompleteSalesOrderRequest request(Long quote,List<CompleteSalesOrderRequest.Item> items,String method,BigDecimal fee){return new CompleteSalesOrderRequest(1L,1L,quote,LocalDate.now(),LocalDate.now().plusDays(7),"STANDARD",items,method,fee);}
    private void parties(){when(customers.findById(1L)).thenReturn(Optional.of(customer()));when(showrooms.findById(1L)).thenReturn(Optional.of(showroom()));}
    private void saves(){when(products.findById(2L)).thenReturn(Optional.of(product()));when(orders.saveAndFlush(any())).thenAnswer(i->{Order o=i.getArgument(0);o.setOrderId(9L);return o;});}
    private Order order(String method,String status){var o=new Order();o.setOrderId(9L);o.setStatus(status);o.setFulfillmentMethod(method);o.setTotalAmount(bd("20500"));o.setRequiredDate(LocalDate.now().plusDays(3));o.setShowroom(showroom());return o;}
    private OrderProduct line(Order o){var l=new OrderProduct();l.setOrder(o);l.setOrderProductId(5L);l.setProduct(product());l.setQuantity(2);l.setUnitPrice(bd("10000"));return l;}
    @Test void quoteTotalIsComputedAndPickupMustBeFree(){assertEquals(0,bd("20500").compareTo(SalesTerms.quoteTotal(quote().getLines(),"DELIVERY",bd("500"))));assertThrows(IllegalArgumentException.class,()->SalesTerms.fee("CUSTOMER_PICKUP",bd("1")));assertThrows(IllegalArgumentException.class,()->SalesTerms.fee("DELIVERY",bd("-1")));}
    @Test void draftQuotationCalculatesTotalInsteadOfTrustingClientEstimate(){var q=quote();q.setQuotationId(null);q.setStatus("DRAFT");q.setQuotationDate(LocalDate.now());q.setEstimatedPrice(bd("1"));when(customers.findById(1L)).thenReturn(Optional.of(customer()));when(products.findByIdForUpdate(2L)).thenReturn(Optional.of(product()));when(quotes.save(any())).thenAnswer(i->i.getArgument(0));var result=new QuotationServiceImpl(quotes,customers,products).createQuotation(q);assertEquals(0,bd("20500").compareTo(result.getEstimatedPrice()));}
    @Test void structuredConversionCopiesApprovedLinesAndDeliveryFee(){parties();saves();when(quotes.findByIdForUpdate(3L)).thenReturn(Optional.of(quote()));var result=sales().create(request(3L,null,null,null));assertEquals(0,bd("20500").compareTo(result.totalAmount()));assertEquals(2,result.items().get(0).quantity());verify(orders).saveAndFlush(argThat(o->"DELIVERY".equals(o.getFulfillmentMethod())&&o.getDeliveryCharge().compareTo(bd("500"))==0));verify(lines).save(argThat(l->"Natural finish".equals(l.getCustomDetails())));}
    @Test void duplicateConversionIsRejected(){parties();when(quotes.findByIdForUpdate(3L)).thenReturn(Optional.of(quote()));when(orders.existsByQuotation_QuotationId(3L)).thenReturn(true);assertThrows(IllegalArgumentException.class,()->sales().create(request(3L,null,null,null)));verify(orders,never()).saveAndFlush(any());}
    @Test void approvedPriceCannotBeOverridden(){parties();when(quotes.findByIdForUpdate(3L)).thenReturn(Optional.of(quote()));assertThrows(IllegalArgumentException.class,()->sales().create(request(3L,List.of(new CompleteSalesOrderRequest.Item(2L,2,bd("9000"),"Natural finish")),null,null)));verify(orders,never()).saveAndFlush(any());}
    @Test void directDeliveryChargeIsIncludedInTotal(){parties();saves();var result=sales().create(request(null,List.of(new CompleteSalesOrderRequest.Item(2L,2,bd("10000"),null)),"DELIVERY",bd("500")));assertEquals(0,bd("20500").compareTo(result.totalAmount()));}
    @Test void collectionDeductsOnlyFurnitureAndCannotRepeat(){var o=order("CUSTOMER_PICKUP","READY_FOR_FULFILLMENT");var rows=List.of(line(o));when(lifecycle.lock(9L)).thenReturn(o);when(lines.findByOrderOrderId(9L)).thenReturn(rows);when(lifecycle.manufacturingReady(o,rows)).thenReturn(true);var s=fulfillment();assertEquals("COMPLETED",s.collect(9L,"Handed to customer","sales").status());assertNotNull(o.getCollectedAt());assertThrows(IllegalArgumentException.class,()->s.collect(9L,"Again","sales"));verify(inventory,times(1)).consume(eq(o),eq(Map.of(2L,2)),anyString());}
    @Test void collectionBlockedBeforeManufacturingApproval(){var o=order("CUSTOMER_PICKUP","CONFIRMED");when(lifecycle.lock(9L)).thenReturn(o);when(lines.findByOrderOrderId(9L)).thenReturn(List.of(line(o)));assertThrows(IllegalArgumentException.class,()->fulfillment().collect(9L,"Test","sales"));verifyNoInteractions(movements,inventory);}
    @Test void existingDeliveryBlocksPickup(){var o=order("CUSTOMER_PICKUP","CONFIRMED");when(lifecycle.lock(9L)).thenReturn(o);when(deliveries.existsByOrder_OrderId(9L)).thenReturn(true);assertThrows(IllegalArgumentException.class,()->fulfillment().collect(9L,"Test","sales"));verifyNoInteractions(movements,inventory);}
    @Test void pickupCannotScheduleDelivery(){var o=order("CUSTOMER_PICKUP","CONFIRMED");when(lifecycle.lock(9L)).thenReturn(o);var service=new DeliveryServiceImpl(deliveries,orders,users,lines,movements,lifecycle,inventory);assertThrows(IllegalArgumentException.class,()->service.createDelivery(9L,new Delivery()));verifyNoInteractions(deliveries,movements);}
    @Test void advanceCreatesSingleInvoiceAndUsesExistingPaymentService(){var o=order("DELIVERY","CONFIRMED");var invoice=new Invoice();invoice.setInvoiceId(10L);invoice.setStatus("PARTIALLY_PAID");when(lifecycle.lock(9L)).thenReturn(o);when(invoiceService.createInvoice(eq(9L),any())).thenReturn(invoice);when(payments.createPayment(eq(10L),any())).thenAnswer(i->{Payment p=i.getArgument(1);p.setPaymentId(4L);p.setInvoice(invoice);return p;});var result=fulfillment().advance(9L,bd("5000"),"CASH");assertEquals(10L,result.invoiceId());assertEquals("PARTIALLY_PAID",result.status());verify(payments).createPayment(eq(10L),argThat(p->p.getAmount().compareTo(bd("5000"))==0));}
    @Test void laterAdvanceReusesExistingInvoice(){var o=order("DELIVERY","IN_PRODUCTION");var invoice=new Invoice();invoice.setInvoiceId(10L);invoice.setStatus("PARTIALLY_PAID");when(lifecycle.lock(9L)).thenReturn(o);when(invoices.findByOrder_OrderId(9L)).thenReturn(Optional.of(invoice));when(payments.createPayment(eq(10L),any())).thenAnswer(i->{Payment p=i.getArgument(1);p.setInvoice(invoice);return p;});fulfillment().advance(9L,bd("2000"),"CASH");verifyNoInteractions(invoiceService);}
    @Test void advanceCannotExceedOrderOrPrecedeConfirmation(){var o=order("DELIVERY","PENDING");when(lifecycle.lock(9L)).thenReturn(o);assertThrows(IllegalArgumentException.class,()->fulfillment().advance(9L,bd("1"),"CASH"));o.setStatus("CONFIRMED");assertThrows(IllegalArgumentException.class,()->fulfillment().advance(9L,bd("30000"),"CASH"));verifyNoInteractions(invoiceService,payments,inventory);}
}
