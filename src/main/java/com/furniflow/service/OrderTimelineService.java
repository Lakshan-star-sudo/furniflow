package com.furniflow.service;

import com.furniflow.repository.*;
import com.furniflow.entity.*;
import com.furniflow.exception.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

/** Read-only projection of persisted business evidence. Never invent historical timestamps. */
@Service
public class OrderTimelineService {
    private final OrderRepository orders;
    private final OrderProductRepository lines;
    private final WorkOrderRepository work;
    private final WorkOrderItemRepository items;
    private final JobRepository jobs;
    private final ProductionStageRepository stages;
    private final QualityCheckRepository checks;
    private final QualityReworkRepository reworks;
    private final FinishedGoodsReceiptRepository receipts;
    private final MaterialIssueRepository issues;
    private final InventoryEventRepository inventory;
    private final StockReservationRepository reservations;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final DeliveryRepository deliveries;
    private final PurchaseOrderRepository purchases;
    private final PurchaseReceiptRepository purchaseReceipts;
    public OrderTimelineService(OrderRepository orders, OrderProductRepository lines, WorkOrderRepository work,
            WorkOrderItemRepository items, JobRepository jobs, ProductionStageRepository stages,
            QualityCheckRepository checks, QualityReworkRepository reworks, FinishedGoodsReceiptRepository receipts,
            MaterialIssueRepository issues, InventoryEventRepository inventory, StockReservationRepository reservations,
            InvoiceRepository invoices, PaymentRepository payments, DeliveryRepository deliveries,
            PurchaseOrderRepository purchases, PurchaseReceiptRepository purchaseReceipts) {
        this.orders=orders; this.lines=lines; this.work=work; this.items=items; this.jobs=jobs;
        this.stages=stages; this.checks=checks; this.reworks=reworks; this.receipts=receipts; this.issues=issues;
        this.inventory=inventory; this.reservations=reservations; this.invoices=invoices; this.payments=payments;
        this.deliveries=deliveries; this.purchases=purchases; this.purchaseReceipts=purchaseReceipts;
    }
    public record Event(String category,String reference,String title,String when,String actor,String detail) {}
    public record Line(String product,int quantity) {}
    public record Allocation(String product,String location,int quantity,String status) {}
    public record Timeline(Long orderId,String customer,String showroom,String status,String fulfillment,
            String requiredDate,BigDecimal total,BigDecimal invoiced,BigDecimal received,String paymentStatus,
            List<Line> furniture,List<Allocation> allocations,List<Event> events) {}
    private static String ref(String prefix,Long id){return prefix+"-"+String.format("%04d",id);}
    private static String str(Object o){return o==null?null:o.toString();}
    private static void add(List<Event> out,String category,String ref,String title,Object date,String actor,String detail){
        out.add(new Event(category,ref,title,str(date),actor,detail));
    }
    @Transactional(readOnly=true)
    public Timeline get(Long id) {
        var o=orders.findById(id).orElseThrow(()->new ResourceNotFoundException("Sales order not found"));
        var events=new ArrayList<Event>();
        if(o.getQuotation()!=null){var q=o.getQuotation();add(events,"Sales",ref("QTN",q.getQuotationId()),"Quotation recorded",q.getQuotationDate(),null,"Current status: "+q.getStatus());}
        add(events,"Sales",ref("SO",id),"Sales order recorded",o.getOrderDate(),null,"Current status: "+o.getStatus());
        for(var w:work.findByOrder_OrderId(id)){
            add(events,"Production",ref("WO",w.getWorkOrderId()),"Manufacturing plan created",w.getCreatedDate(),null,"Current status: "+w.getStatus());
            issues.findByWorkOrderWorkOrderId(w.getWorkOrderId()).ifPresent(i->add(events,"Materials",ref("MI",i.getIssueId()),"Raw materials issued",i.getIssuedAt(),null,ref("WO",w.getWorkOrderId())));
            for(var p:purchases.findByWorkOrder_WorkOrderId(w.getWorkOrderId())){
                add(events,"Materials",ref("PO",p.id),"Purchase order created",p.createdDate,p.createdBy,"Current status: "+p.status);
                if(p.approvedAt!=null)add(events,"Materials",ref("PO",p.id),"Purchase approved",p.approvedAt,p.approvedBy,null);
                if(p.cancelledAt!=null)add(events,"Materials",ref("PO",p.id),"Purchase cancelled",p.cancelledAt,p.cancelledBy,null);
                for(var r:purchaseReceipts.findByPurchaseOrder_IdOrderByIdAsc(p.id))add(events,"Materials",ref("GRN",r.id),"Supplier goods received",r.receivedAt,r.receivedBy,ref("PO",p.id));
            }
            for(var item:items.findByWorkOrder_WorkOrderId(w.getWorkOrderId())){
                for(var job:jobs.findByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId())){
                    for(var stage:stages.findByJob_JobId(job.getJobId())){
                        String sr=ref("STG",stage.getStageId());
                        // Legacy dates may be planned dates. Label them as recorded dates, not actual timestamps.
                        add(events,"Production",sr,stage.getStageName()+" — recorded stage",stage.getStartDate(),null,"Current stage status: "+stage.getStatus()+"; recorded start date (may be planned)");
                        if(stage.getEndDate()!=null && "COMPLETED".equals(stage.getStatus()))add(events,"Production",sr,stage.getStageName()+" — completion date on record",stage.getEndDate(),null,null);
                        for(var q:checks.findByProductionStage_StageId(stage.getStageId()))add(events,"Quality",ref("QC",q.getQualityCheckId()),"Inspection "+q.getResult(),q.getCheckDate(),q.getInspectorEmail(),stage.getStageName()+" — "+Objects.toString(q.getRemarks(),""));
                        for(var r:reworks.findByStage_StageIdOrderByReworkIdDesc(stage.getStageId())){
                            add(events,"Quality",ref("RW",r.getReworkId()),"Corrective work requested",r.getCreatedAt(),null,r.getCorrectiveAction());
                            if(r.getCompletedAt()!=null)add(events,"Quality",ref("RW",r.getReworkId()),"Corrective work completed",r.getCompletedAt(),r.getCompletedBy(),r.getCompletionNotes());
                        }
                    }
                }
                receipts.findByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId()).ifPresent(r->add(events,"Inventory",ref("FG",r.getReceiptId()),"Finished goods received",r.getReceivedAt(),r.getReceivedBy(),"Quantity: "+item.getQuantity()));
            }
        }
        for(var e:inventory.findByOrderIdOrderByIdAsc(id))add(events,"Inventory",ref("IE",e.id),e.action.replace('_',' '),e.recordedAt,e.actor,"Product #"+e.productId+" · "+e.quantity+" unit(s) · "+Objects.toString(e.sourceLocation,"—")+" → "+Objects.toString(e.targetLocation,"—"));
        var invoice=invoices.findByOrder_OrderId(id); BigDecimal invoiced=null, paid=BigDecimal.ZERO; String paymentStatus="NOT_INVOICED";
        if(invoice.isPresent()){
            var i=invoice.get();invoiced=i.getTotalAmount();paymentStatus=i.getStatus();
            add(events,"Finance",ref("INV",i.getInvoiceId()),"Invoice created",i.getInvoiceDate(),null,"LKR "+invoiced);
            for(var p:payments.findByInvoice_InvoiceId(i.getInvoiceId())){if(p.getAmount()!=null)paid=paid.add(p.getAmount());add(events,"Finance",ref("PAY",p.getPaymentId()),"Payment recorded",p.getPaymentDate(),null,"LKR "+p.getAmount()+" · "+p.getPaymentMethod());}
        }
        for(var d:deliveries.findByOrder_OrderId(id)){
            String dr=ref("DLV",d.getDeliveryId());
            if(d.getScheduledAt()!=null)add(events,"Fulfillment",dr,"Delivery scheduled",d.getScheduledAt(),d.getScheduledBy(),null);
            if(d.getDispatchedAt()!=null)add(events,"Fulfillment",dr,"Delivery dispatched",d.getDispatchedAt(),d.getDispatchedBy(),null);
            if(d.getDeliveredAt()!=null)add(events,"Fulfillment",dr,"Delivery completed",d.getDeliveredAt(),d.getDeliveredBy(),d.hasProofSignature()?(d.getProofRecipient()==null?"Customer signature captured":"Received by "+d.getProofRecipient()+" · Customer signature captured"):(d.getProofRecipient()==null?null:"Received by "+d.getProofRecipient()));
            add(events,"Fulfillment",dr,"Delivery scheduled date",d.getDeliveryDate(),null,"Planned date, not actual handover time");
            add(events,"Fulfillment",dr,"Delivery status: "+d.getStatus(),null,null,"Current record; assigned driver: "+(d.getDriver()==null?"Unassigned":d.getDriver().getName()));
        }
        if(o.getCollectedAt()!=null)add(events,"Fulfillment",ref("SO",id),"Customer collection confirmed",o.getCollectedAt(),o.getCollectedBy(),o.getCollectionNote());
        events.sort(Comparator.comparing(Event::when,Comparator.nullsLast(Comparator.naturalOrder())).thenComparing(Event::reference));
        var furniture=lines.findByOrderOrderId(id).stream().map(l->new Line(l.getProduct().getProductName(),Objects.requireNonNullElse(l.getQuantity(),0))).toList();
        var allocations=reservations.findByOrder_OrderId(id).stream().map(r->new Allocation(r.product.getProductName(),r.locationKey,r.quantity,r.status)).toList();
        return new Timeline(id,o.getCustomer().getName(),o.getShowroom().getShowroomName(),o.getStatus(),
                Objects.toString(o.getFulfillmentMethod(),"LEGACY_DELIVERY"),str(o.getRequiredDate()),o.getTotalAmount(),invoiced,paid,paymentStatus,furniture,allocations,events);
    }
}
