package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import java.math.BigDecimal;
import java.time.*;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Read-only management reports. Date ranges select records, not historical snapshots. */
@Service
@Transactional(readOnly=true, isolation=Isolation.REPEATABLE_READ)
public class BusinessReportService {
    private final OrderRepository orders;
    private final OrderProductRepository orderLines;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final LocationInventoryService inventory;
    private final MaterialRepository materials;
    private final WorkOrderRepository work;
    private final QualityCheckRepository quality;
    private final FinishedGoodsReceiptRepository receipts;
    private final PurchaseOrderRepository purchases;
    private final PurchaseOrderLineRepository purchaseLines;
    private final DeliveryRepository deliveries;

    public BusinessReportService(OrderRepository orders, OrderProductRepository orderLines,
            InvoiceRepository invoices, PaymentRepository payments, LocationInventoryService inventory,
            MaterialRepository materials, WorkOrderRepository work, QualityCheckRepository quality,
            FinishedGoodsReceiptRepository receipts, PurchaseOrderRepository purchases,
            PurchaseOrderLineRepository purchaseLines, DeliveryRepository deliveries) {
        this.orders=orders; this.orderLines=orderLines; this.invoices=invoices; this.payments=payments;
        this.inventory=inventory; this.materials=materials; this.work=work; this.quality=quality;
        this.receipts=receipts; this.purchases=purchases; this.purchaseLines=purchaseLines; this.deliveries=deliveries;
    }
    public record Metric(String label, Number value, String unit) {}
    public record Table(String title, List<String> columns, List<List<Object>> rows) {}
    public record Report(String title, String basis, String generatedAt, List<Metric> metrics,
                         Map<String,Long> breakdown, String breakdownLabel, List<Table> tables) {}
    record Range(LocalDate from,LocalDate to) {
        boolean includes(LocalDate date){return from==null&&to==null || date!=null&&(from==null||!date.isBefore(from))&&(to==null||!date.isAfter(to));}
    }
    static Range range(String from,String to){
        try {
            LocalDate start=from==null||from.isBlank()?null:LocalDate.parse(from);
            LocalDate end=to==null||to.isBlank()?null:LocalDate.parse(to);
            if(start!=null&&end!=null&&start.isAfter(end))throw new IllegalArgumentException("From date must not be after To date");
            return new Range(start,end);
        } catch(java.time.format.DateTimeParseException e){throw new IllegalArgumentException("Use dates in YYYY-MM-DD format");}
    }
    public Report get(String type,String from,String to){
        Range r=range(from,to);
        return switch(type){
            case "sales" -> sales(r);
            case "finance" -> finance(r);
            case "inventory" -> inventory();
            case "production" -> production(r);
            case "purchasing" -> purchasing(r);
            case "delivery" -> delivery(r);
            default -> throw new IllegalArgumentException("Unknown report type");
        };
    }
    private static String text(Object o){return o==null?"—":o.toString();}
    private static String ref(String prefix,Long id){return id==null?"—":prefix+"-"+String.format("%04d",id);}
    private static BigDecimal money(BigDecimal n){return n==null?BigDecimal.ZERO:n;}
    private static int units(Integer n){return n==null?0:n;}
    private static List<Object> row(Object... cells){return Arrays.stream(cells).map(o->o==null?"—":o).toList();}
    private static Table table(String title,List<List<Object>> rows,String... cols){return new Table(title,List.of(cols),rows);}
    private static Metric count(String label,long value){return new Metric(label,value,"");}
    private static Metric amount(String label,BigDecimal value){return new Metric(label,value,"LKR");}
    private static <T> BigDecimal sum(Collection<T> rows,Function<T,BigDecimal> f){return rows.stream().map(f).map(BusinessReportService::money).reduce(BigDecimal.ZERO,BigDecimal::add);}
    private static <T> Map<String,Long> group(Collection<T> rows,Function<T,String> f){return rows.stream().collect(Collectors.groupingBy(x->text(f.apply(x)),TreeMap::new,Collectors.counting()));}
    private static Report report(String title,String basis,List<Metric> metrics,Map<String,Long> group,String groupLabel,Table... tables){return new Report(title,basis,LocalDateTime.now().toString(),metrics,group,groupLabel,List.of(tables));}
    private Report sales(Range r){
        var selected=orders.findAll().stream().filter(o->r.includes(o.getOrderDate())).sorted(Comparator.comparing(Order::getOrderId)).toList();
        var byOrder=orderLines.findAll().stream().filter(l->l.getOrder()!=null).collect(Collectors.groupingBy(l->l.getOrder().getOrderId()));
        var committed=selected.stream().filter(o->Set.of("CONFIRMED","IN_PRODUCTION","READY_FOR_FULFILLMENT","IN_TRANSIT","COMPLETED").contains(text(o.getStatus()))).toList();
        var detail=selected.stream().map(o->{var lines=byOrder.getOrDefault(o.getOrderId(),List.of());return row(ref("SO",o.getOrderId()),text(o.getOrderDate()),o.getCustomer()==null?null:o.getCustomer().getName(),o.getShowroom()==null?null:o.getShowroom().getShowroomName(),o.getFulfillmentMethod()==null?"Legacy delivery":o.getFulfillmentMethod(),lines.size(),lines.stream().mapToLong(l->units(l.getQuantity())).sum(),o.getDeliveryCharge(),o.getTotalAmount(),o.getStatus());}).toList();
        return report("Sales report","Order creation date; current order status. Committed value excludes pending, cancelled and unknown statuses. Order value is not cash receipts or recognized revenue.",List.of(count("Orders",selected.size()),count("Committed orders",committed.size()),amount("Committed order value",sum(committed,Order::getTotalAmount)),count("Completed orders",selected.stream().filter(o->"COMPLETED".equals(o.getStatus())).count())),group(selected,Order::getStatus),"Orders by current status",table("Sales order register",detail,"Order","Order date","Customer","Showroom","Fulfillment","Product lines","Units","Delivery fee (LKR)","Order total (LKR)","Status"));
    }
    private Report finance(Range r){
        var selected=invoices.findAll().stream().filter(i->r.includes(i.getInvoiceDate())).sorted(Comparator.comparing(Invoice::getInvoiceId)).toList();
        var all=payments.findAll();
        var linked=all.stream().filter(p->p.getInvoice()!=null).collect(Collectors.groupingBy(p->p.getInvoice().getInvoiceId(),Collectors.reducing(BigDecimal.ZERO,p->money(p.getAmount()),BigDecimal::add)));
        var cash=all.stream().filter(p->r.includes(p.getPaymentDate())).sorted(Comparator.comparing(Payment::getPaymentId)).toList();
        BigDecimal outstanding=BigDecimal.ZERO,overpaid=BigDecimal.ZERO;
        List<List<Object>> invoiceRows=new ArrayList<>();
        for(var i:selected){var paid=linked.getOrDefault(i.getInvoiceId(),BigDecimal.ZERO);var balance=money(i.getTotalAmount()).subtract(paid);outstanding=outstanding.add(balance.max(BigDecimal.ZERO));overpaid=overpaid.add(balance.negate().max(BigDecimal.ZERO));invoiceRows.add(row(ref("INV",i.getInvoiceId()),i.getOrder()==null?null:ref("SO",i.getOrder().getOrderId()),text(i.getInvoiceDate()),text(i.getDueDate()),i.getTotalAmount(),paid,balance,i.getStatus()));}
        var cashRows=cash.stream().map(p->row(ref("PAY",p.getPaymentId()),p.getInvoice()==null?null:ref("INV",p.getInvoice().getInvoiceId()),text(p.getPaymentDate()),p.getPaymentMethod(),p.getAmount())).toList();
        return report("Finance report","Invoices selected by invoice date; invoice balances use all recorded payments, including payments outside the range. Cash receipts use payment date independently. Negative balances indicate overpayment; no profit or supplier payables calculated.",List.of(amount("Invoice value",sum(selected,Invoice::getTotalAmount)),amount("Cash received in period",sum(cash,Payment::getAmount)),amount("Current outstanding on selected invoices",outstanding),amount("Overpayment on selected invoices",overpaid)),group(selected,Invoice::getStatus),"Invoices by recorded status",table("Invoice balances",invoiceRows,"Invoice","Order","Invoice date","Due date","Invoice total (LKR)","All payments (LKR)","Balance (LKR)","Status"),table("Payments in selected period",cashRows,"Payment","Invoice","Payment date","Method","Amount (LKR)"));
    }
    private Report inventory(){
        var s=inventory.snapshot();
        var loc=s.locations().stream().collect(Collectors.toMap(LocationInventoryService.Location::key,LocationInventoryService.Location::label));
        var b=s.balances(); var m=materials.findAll().stream().sorted(Comparator.comparing(Material::getMaterialId)).toList();
        var detail=b.stream().map(x->row(ref("PRD",x.productId()),x.productName(),loc.getOrDefault(x.locationKey(),x.locationKey()),x.physical(),x.reserved(),x.available(),x.physical()<0||x.reserved()<0||x.available()<0?"REVIEW":"OK")).toList();
        var raw=m.stream().map(x->row(ref("MAT",x.getMaterialId()),x.getMaterialName(),x.getWarehouse()==null?null:x.getWarehouse().getWarehouseName(),x.getQuantityInStock(),x.getUnit(),x.getMinimumStockLevel(),materialState(x))).toList();
        return report("Inventory report","Current snapshot only; no historical date filter. Unallocated is company stock with no verified location. Raw-material quantities are not added across different units. Review negative balances rather than silently correcting them.",List.of(count("Furniture physical units",b.stream().mapToLong(LocationInventoryService.Balance::physical).sum()),count("Reserved furniture units",b.stream().mapToLong(LocationInventoryService.Balance::reserved).sum()),count("Available furniture units",b.stream().mapToLong(LocationInventoryService.Balance::available).sum()),count("Materials at or below minimum",m.stream().filter(x->"LOW".equals(materialState(x))).count())),group(m,BusinessReportService::materialState),"Raw material stock alerts",table("Finished furniture by location",detail,"Product","Furniture","Location","Physical units","Reserved units","Available units","Check"),table("Raw material inventory",raw,"Material","Name","Warehouse","Quantity","Unit","Minimum","Stock alert"));
    }
    static String materialState(Material m){return m.getQuantityInStock()==null||m.getMinimumStockLevel()==null||m.getQuantityInStock().signum()<0?"REVIEW":m.getQuantityInStock().compareTo(m.getMinimumStockLevel())<=0?"LOW":"OK";}
    private Report production(Range r){
        var w=work.findAll().stream().filter(x->r.includes(x.getCreatedDate())).sorted(Comparator.comparing(WorkOrder::getWorkOrderId)).toList();
        var q=quality.findAll().stream().filter(x->r.includes(x.getCheckDate())).sorted(Comparator.comparing(QualityCheck::getQualityCheckId)).toList();
        var f=receipts.findAll().stream().filter(x->r.includes(x.getReceivedAt()==null?null:x.getReceivedAt().toLocalDate())).toList();
        var wr=w.stream().map(x->row(ref("WO",x.getWorkOrderId()),x.getOrder()==null?null:ref("SO",x.getOrder().getOrderId()),text(x.getCreatedDate()),text(x.getPlannedCompletionDate()),x.getStatus())).toList();
        var qr=q.stream().map(x->row(ref("QC",x.getQualityCheckId()),x.getProductionStage()==null?null:ref("STG",x.getProductionStage().getStageId()),text(x.getCheckDate()),x.getResult(),x.getInspectorEmail())).toList();
        var fr=f.stream().map(x->row(ref("FGR",x.getReceiptId()),x.getWorkOrderItem()==null?null:ref("ITEM",x.getWorkOrderItem().getWorkOrderItemId()),text(x.getReceivedAt()),x.getMovement()==null?null:x.getMovement().getQuantity(),x.getReceivedBy())).toList();
        long passed=q.stream().filter(x->"PASSED".equals(x.getResult())).count(),failed=q.stream().filter(x->"FAILED".equals(x.getResult())).count();
        return report("Production & quality report","Work orders by creation date and current status; inspections by check date (attempts, not unique products); receipts by recorded receipt date. Undated records are included only in all-time view.",List.of(count("Work orders",w.size()),count("Completed work orders",w.stream().filter(x->"COMPLETED".equals(x.getStatus())).count()),count("Passed inspections",passed),count("Failed inspections",failed),count("Finished goods receipt records",f.size())),group(w,WorkOrder::getStatus),"Work orders by current status",table("Work orders",wr,"Work order","Sales order","Created","Planned completion","Status"),table("Quality inspection attempts",qr,"Inspection","Stage","Check date","Result","Inspector"),table("Finished goods receipts",fr,"Receipt","Work item","Received at","Units","Received by"));
    }
    private Report purchasing(Range r){
        var po=purchases.findAll().stream().filter(x->r.includes(x.createdDate)).sorted(Comparator.comparing(x->x.id)).toList();
        var byPo=purchaseLines.findAll().stream().filter(x->x.purchaseOrder!=null).collect(Collectors.groupingBy(x->x.purchaseOrder.id));
        var detail=new ArrayList<List<Object>>(); var lineRows=new ArrayList<List<Object>>(); BigDecimal committed=BigDecimal.ZERO;
        for(var p:po){var lines=byPo.getOrDefault(p.id,List.of());var value=sum(lines,l->money(l.quantity).multiply(money(l.unitPrice)));if(Set.of("APPROVED","PARTIALLY_RECEIVED","RECEIVED").contains(text(p.status)))committed=committed.add(value);detail.add(row(ref("PO",p.id),p.supplier==null?null:p.supplier.getSupplierName(),text(p.createdDate),text(p.expectedDate),p.status,value));for(var l:lines)lineRows.add(row(ref("PO",p.id),p.status,l.materialName,l.unit,l.quantity,l.receivedQuantity,money(l.quantity).subtract(money(l.receivedQuantity)),l.unitPrice));}
        return report("Purchasing report","Purchase orders by creation date; current receipt quantities. Line value is ordered quantity × agreed unit price, not supplier payments. Quantities are kept in their original units.",List.of(count("Purchase orders",po.size()),amount("Approved / received order value",committed),count("Partially received orders",po.stream().filter(x->"PARTIALLY_RECEIVED".equals(x.status)).count()),count("Received orders",po.stream().filter(x->"RECEIVED".equals(x.status)).count())),group(po,x->x.status),"Purchase orders by current status",table("Purchase order register",detail,"Purchase order","Supplier","Created","Expected","Status","Ordered value (LKR)"),table("Purchase lines and current receipts",lineRows,"Purchase order","Status","Material","Unit","Ordered","Received","Remaining on line","Unit price (LKR)"));
    }
    private Report delivery(Range r){
        var d=deliveries.findAll().stream().filter(x->r.includes(x.getDeliveryDate())).sorted(Comparator.comparing(Delivery::getDeliveryId)).toList();
        var detail=d.stream().map(x->row(ref("DLV",x.getDeliveryId()),x.getOrder()==null?null:ref("SO",x.getOrder().getOrderId()),text(x.getDeliveryDate()),x.getDriver()==null?null:x.getDriver().getName(),x.getStatus(),text(x.getDispatchedAt()),text(x.getDeliveredAt()))).toList();
        return report("Delivery report","Records selected by scheduled delivery date; current status, not actual completion count for the period. Actual timestamps shown only where recorded. Historical duplicate delivery records are not silently merged; pickup is excluded.",List.of(count("Delivery records",d.size()),count("Pending",d.stream().filter(x->"PENDING".equals(x.getStatus())).count()),count("In transit",d.stream().filter(x->"IN_TRANSIT".equals(x.getStatus())).count()),count("Delivered",d.stream().filter(x->"DELIVERED".equals(x.getStatus())).count())),group(d,Delivery::getStatus),"Delivery records by current status",table("Delivery register",detail,"Delivery","Order","Scheduled date","Driver","Status","Actual dispatch","Actual delivery"));
    }
}
