package com.furniflow.service;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
@Service
public class SalesFulfillmentService {
    private final OrderRepository orders; private final OrderProductRepository lines; private final DeliveryRepository deliveries;
    private final OrderLifecycleService lifecycle; private final ProductStockMovementService movements;
    private final LocationInventoryService inventory; private final InvoiceRepository invoices; private final InvoiceService invoiceService; private final PaymentService payments;
    public SalesFulfillmentService(OrderRepository orders,OrderProductRepository lines,DeliveryRepository deliveries,OrderLifecycleService lifecycle,ProductStockMovementService movements,InvoiceRepository invoices,InvoiceService invoiceService,PaymentService payments,LocationInventoryService inventory){this.inventory=inventory;this.orders=orders;this.lines=lines;this.deliveries=deliveries;this.lifecycle=lifecycle;this.movements=movements;this.invoices=invoices;this.invoiceService=invoiceService;this.payments=payments;}
    public record CollectionResult(Long orderId,String status,LocalDateTime collectedAt,String collectedBy){}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public CollectionResult collect(Long id,String note,String actor){
        Order order=lifecycle.lock(id);
        if(!"CUSTOMER_PICKUP".equals(order.getFulfillmentMethod()))throw new IllegalArgumentException("Order is not a customer pickup");
        if(order.getCollectedAt()!=null||"COMPLETED".equals(order.getStatus()))throw new IllegalArgumentException("Order already collected");
        if(!Set.of("CONFIRMED","READY_FOR_FULFILLMENT").contains(order.getStatus()))throw new IllegalArgumentException("Order not ready for collection");
        if(deliveries.existsByOrder_OrderId(id))throw new IllegalArgumentException("Existing delivery record; review before collection");
        var rows=lines.findByOrderOrderId(id);
        if(!lifecycle.manufacturingReady(order,rows))throw new IllegalArgumentException("Manufactured items must be approved and received before collection");
        if(note!=null&&note.length()>500)throw new IllegalArgumentException("Collection notes must not exceed 500 characters");
        var quantities=new TreeMap<Long,Integer>();
        for(var row:rows) quantities.merge(row.getProduct().getProductId(),row.getQuantity(),Math::addExact);
        inventory.consume(order,quantities,"Customer pickup SO-"+id);
        order.setCollectedAt(LocalDateTime.now());order.setCollectedBy(actor);order.setCollectionNote(note==null?"":note.trim());order.setStatus("COMPLETED");orders.save(order);
        return new CollectionResult(id,order.getStatus(),order.getCollectedAt(),actor);
    }
    public record AdvanceResult(Long invoiceId,Long paymentId,String status){}
    @Transactional(isolation=Isolation.READ_COMMITTED)
    public AdvanceResult advance(Long id,BigDecimal amount,String method){
        var order=lifecycle.lock(id);
        if(!Set.of("CONFIRMED","IN_PRODUCTION","READY_FOR_FULFILLMENT").contains(order.getStatus()))throw new IllegalArgumentException("Confirm the order before recording an advance payment");
        if(amount==null||amount.signum()<=0||amount.scale()>2||amount.compareTo(order.getTotalAmount())>0)throw new IllegalArgumentException("Invalid advance amount");
        if(method==null||!Set.of("CASH","CARD","BANK_TRANSFER").contains(method))throw new IllegalArgumentException("Select a payment method");
        // One invoice per order; never create a second financial ledger for deposits.
        var invoice=invoices.findByOrder_OrderId(id).orElseGet(()->{var i=new Invoice();i.setInvoiceDate(LocalDate.now());i.setDueDate(order.getRequiredDate().isBefore(LocalDate.now())?LocalDate.now():order.getRequiredDate());return invoiceService.createInvoice(id,i);});
        var p=new Payment();p.setAmount(amount);p.setPaymentMethod(method);p.setPaymentDate(LocalDate.now());
        var saved=payments.createPayment(invoice.getInvoiceId(),p);
        return new AdvanceResult(invoice.getInvoiceId(),saved.getPaymentId(),saved.getInvoice().getStatus());
    }
}
