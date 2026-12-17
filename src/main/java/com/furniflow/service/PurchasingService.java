package com.furniflow.service;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.*;
import java.time.*;
import java.util.*;

/** Purchase quantities and ledger entries are committed in one transaction. */
@Service
public class PurchasingService {
 public record LineInput(Long materialId,BigDecimal quantity,BigDecimal unitPrice){}
 public record Create(Long supplierId,Long workOrderId,LocalDate expectedDate,String notes,List<LineInput> lines){}
 public record ReceiveLine(Long lineId,BigDecimal quantity){}
 public record Receive(String reference,String notes,List<ReceiveLine> lines){}
 public record Line(Long id,Long materialId,String materialName,String unit,BigDecimal quantity,BigDecimal received,BigDecimal remaining,BigDecimal unitPrice,BigDecimal total){}
 public record ReceiptLine(Long lineId,String materialName,String unit,BigDecimal quantity,Long movementId){}
 public record Receipt(Long id,String reference,LocalDateTime receivedAt,String receivedBy,String notes,List<ReceiptLine> lines){}
 public record View(Long id,Long supplierId,String supplierName,Long workOrderId,String status,LocalDate createdDate,LocalDate expectedDate,String notes,String createdBy,LocalDateTime approvedAt,String approvedBy,LocalDateTime cancelledAt,String cancelledBy,BigDecimal total,List<Line> lines,List<Receipt> receipts){}
 public record Suggestion(Long materialId,String materialName,String unit,BigDecimal required,BigDecimal available,BigDecimal shortage,BigDecimal openPurchaseQuantity,BigDecimal suggestedQuantity,BigDecimal unitCost){}
 public record MaterialOption(Long id,String name,String unit,BigDecimal unitCost,BigDecimal stock,String warehouse){}
 public record SupplierOption(Long id,String name){}
 public record Options(List<MaterialOption> materials,List<SupplierOption> suppliers){}
 private final PurchaseOrderRepository orders;
 private final PurchaseOrderLineRepository lines;
 private final PurchaseReceiptRepository receipts;
 private final PurchaseReceiptLineRepository receiptLines;
 private final SupplierRepository suppliers;
 private final MaterialRepository materials;
 private final WorkOrderRepository workOrders;
 private final StockMovementRepository movements;
 private final MaterialIssueService issues;
 public PurchasingService(PurchaseOrderRepository orders,PurchaseOrderLineRepository lines,PurchaseReceiptRepository receipts,PurchaseReceiptLineRepository receiptLines,SupplierRepository suppliers,MaterialRepository materials,WorkOrderRepository workOrders,StockMovementRepository movements,MaterialIssueService issues){this.orders=orders;this.lines=lines;this.receipts=receipts;this.receiptLines=receiptLines;this.suppliers=suppliers;this.materials=materials;this.workOrders=workOrders;this.movements=movements;this.issues=issues;}
 private static IllegalArgumentException invalid(String s){return new IllegalArgumentException(s);}
 private static String text(String s,int max){String t=s==null?"":s.trim();if(t.length()>max)throw invalid("Text exceeds "+max+" characters");return t;}
 private static BigDecimal decimal(BigDecimal value,int scale,int precision,boolean zeroAllowed){
  if(value==null||value.signum()<0||(!zeroAllowed&&value.signum()==0))throw invalid("Enter a valid "+(zeroAllowed?"non-negative":"positive")+" quantity or price");
  BigDecimal n;try{n=value.setScale(scale,RoundingMode.UNNECESSARY);}catch(ArithmeticException e){throw invalid("Maximum "+scale+" decimal places allowed");}
  if(n.precision()>precision)throw invalid("Quantity or price exceeds allowed size");return n;
 }
 private static BigDecimal quantity(BigDecimal v){return decimal(v,3,12,false);}
 private static BigDecimal price(BigDecimal v){return decimal(v,2,10,true);}
 private static BigDecimal remaining(PurchaseOrderLine l){return l.quantity.subtract(l.receivedQuantity);}
 private static BigDecimal total(PurchaseOrderLine l){return l.quantity.multiply(l.unitPrice).setScale(2,RoundingMode.HALF_UP);}
 private PurchaseOrder locked(Long id){return orders.lock(id).orElseThrow(()->invalid("Purchase order not found"));}
 private Material material(Long id){if(id==null)throw invalid("Select a material");return materials.findById(id).orElseThrow(()->invalid("Material not found: "+id));}
 private void active(Material m){if(!"ACTIVE".equals(m.getStatus()))throw invalid("Material is inactive: "+m.getMaterialName());}
 private View view(PurchaseOrder p){
  var ls=lines.findByPurchaseOrder_IdOrderByIdAsc(p.id);
  var rs=receipts.findByPurchaseOrder_IdOrderByIdAsc(p.id).stream().map(r->new Receipt(r.id,r.reference,r.receivedAt,r.receivedBy,r.notes,receiptLines.findByReceipt_IdOrderByIdAsc(r.id).stream().map(x->new ReceiptLine(x.orderLine.id,x.orderLine.materialName,x.orderLine.unit,x.quantity,x.movement.getMovementId())).toList())).toList();
  return new View(p.id,p.supplier.getSupplierId(),p.supplier.getSupplierName(),p.workOrder==null?null:p.workOrder.getWorkOrderId(),p.status,p.createdDate,p.expectedDate,p.notes,p.createdBy,p.approvedAt,p.approvedBy,p.cancelledAt,p.cancelledBy,ls.stream().map(PurchasingService::total).reduce(BigDecimal.ZERO,BigDecimal::add),ls.stream().map(l->new Line(l.id,l.materialId,l.materialName,l.unit,l.quantity,l.receivedQuantity,remaining(l),l.unitPrice,total(l))).toList(),rs);
 }
 @Transactional(readOnly=true) public List<View> list(){return orders.findAllByOrderByIdDesc().stream().map(this::view).toList();}
 @Transactional(readOnly=true) public Options options(){return new Options(materials.findAll().stream().filter(m->"ACTIVE".equals(m.getStatus())).map(m->new MaterialOption(m.getMaterialId(),m.getMaterialName(),m.getUnit(),m.getUnitCost(),m.getQuantityInStock(),m.getWarehouse()==null?"":m.getWarehouse().getWarehouseName())).toList(),suppliers.findAll().stream().map(s->new SupplierOption(s.getSupplierId(),s.getSupplierName())).toList());}
 @Transactional(readOnly=true) public List<Suggestion> suggestions(Long workId){
  Map<Long,BigDecimal> outstanding=new HashMap<>();
  var open=workId==null?lines.openLines():lines.openLinesForWork(workId);
  for(var l:open)outstanding.merge(l.materialId,remaining(l),BigDecimal::add);
  List<Suggestion> result=new ArrayList<>();
  if(workId!=null){var preview=issues.preview(workId);if(preview.issued())return List.of();if(!preview.missingBomProductIds().isEmpty())throw invalid("Complete missing BOMs before purchasing for this work order");
   for(var l:preview.materials())if(l.shortage().signum()>0){var m=material(l.materialId());active(m);var pending=outstanding.getOrDefault(l.materialId(),BigDecimal.ZERO);result.add(new Suggestion(l.materialId(),l.materialName(),l.unit(),l.required(),l.available(),l.shortage(),pending,l.shortage().subtract(pending).max(BigDecimal.ZERO),m.getUnitCost()));}
  }else for(var m:materials.findLowStockMaterials()){
   var shortage=m.getMinimumStockLevel().subtract(m.getQuantityInStock()).max(BigDecimal.ZERO);var pending=outstanding.getOrDefault(m.getMaterialId(),BigDecimal.ZERO);result.add(new Suggestion(m.getMaterialId(),m.getMaterialName(),m.getUnit(),m.getMinimumStockLevel(),m.getQuantityInStock(),shortage,pending,shortage.subtract(pending).max(BigDecimal.ZERO),m.getUnitCost()));
  }return result;
 }
 @Transactional public View create(Create request,String actor){
  if(request==null||request.supplierId()==null||request.lines()==null||request.lines().isEmpty()||request.lines().size()>100)throw invalid("Select a supplier and enter 1–100 material lines");
  var supplier=suppliers.findById(request.supplierId()).orElseThrow(()->invalid("Supplier not found"));
  var po=new PurchaseOrder();po.supplier=supplier;po.status="DRAFT";po.createdDate=LocalDate.now();po.createdBy=text(actor,255);po.notes=text(request.notes(),500);po.expectedDate=request.expectedDate();
  if(po.expectedDate!=null&&po.expectedDate.isBefore(po.createdDate))throw invalid("Expected date cannot precede the order date");
  if(request.workOrderId()!=null){po.workOrder=workOrders.findById(request.workOrderId()).orElseThrow(()->invalid("Work order not found"));if(!Set.of("PENDING","IN_PROGRESS").contains(po.workOrder.getStatus()))throw invalid("Choose an active work order");}
  Set<Long> seen=new HashSet<>();List<PurchaseOrderLine> pending=new ArrayList<>();
  for(var in:request.lines()){
   if(in==null||!seen.add(in.materialId()))throw invalid("Each material must appear only once per purchase order");
   Material m=material(in.materialId());active(m);var l=new PurchaseOrderLine();l.purchaseOrder=po;l.materialId=m.getMaterialId();l.materialName=m.getMaterialName();l.unit=m.getUnit();l.quantity=quantity(in.quantity());l.unitPrice=price(in.unitPrice());pending.add(l);
  }
  orders.saveAndFlush(po);lines.saveAllAndFlush(pending);return view(po);
 }
 @Transactional public View approve(Long id,String actor){var p=locked(id);if(!"DRAFT".equals(p.status))throw invalid("Only draft purchase orders can be approved");if(lines.findByPurchaseOrder_IdOrderByIdAsc(id).isEmpty())throw invalid("Purchase order has no lines");p.status="APPROVED";p.approvedAt=LocalDateTime.now();p.approvedBy=text(actor,255);orders.save(p);return view(p);}
 @Transactional public View cancel(Long id,String actor){var p=locked(id);if(!Set.of("DRAFT","APPROVED").contains(p.status))throw invalid("Only unreceived draft or approved orders can be cancelled");if(lines.findByPurchaseOrder_IdOrderByIdAsc(id).stream().anyMatch(l->l.receivedQuantity.signum()>0))throw invalid("Cannot cancel a purchase order with receipts");p.status="CANCELLED";p.cancelledAt=LocalDateTime.now();p.cancelledBy=text(actor,255);orders.save(p);return view(p);}
 @Transactional public View receive(Long id,Receive request,String actor){
  var p=locked(id);
  if(request==null||request.lines()==null||request.lines().isEmpty()||request.lines().size()>100)throw invalid("Enter receipt quantities");
  String reference=text(request.reference(),80).toUpperCase(Locale.ROOT);if(reference.isEmpty())throw invalid("Supplier delivery note / receipt reference is required");
  if(receipts.existsByPurchaseOrder_IdAndReference(id,reference))throw invalid("This receipt reference was already recorded. Stock has not been changed again.");
  if(!Set.of("APPROVED","PARTIALLY_RECEIVED").contains(p.status))throw invalid("Only approved or partially received purchase orders can receive stock");
  String notes=text(request.notes(),500);var ls=lines.findByPurchaseOrder_IdOrderByIdAsc(id);Map<Long,PurchaseOrderLine> byId=new HashMap<>();for(var l:ls)byId.put(l.id,l);
  Map<Long,ReceiveLine> selected=new TreeMap<>();Set<Long> seen=new HashSet<>();
  for(var in:request.lines()){
   if(in==null||in.lineId()==null||!seen.add(in.lineId()))throw invalid("Duplicate or missing purchase line");var l=byId.get(in.lineId());if(l==null)throw invalid("Receipt line does not belong to this order");var qty=quantity(in.quantity());if(qty.compareTo(remaining(l))>0)throw invalid("Receipt exceeds outstanding quantity for "+l.materialName);selected.put(l.materialId,new ReceiveLine(l.id,qty));
  }
  // Lock the same material rows, in the same order, as BOM issuing.
  Map<Long,Material> locked=new TreeMap<>();
  for(var e:selected.entrySet()){
   Material m=materials.findByIdForUpdate(e.getKey()).orElseThrow(()->invalid("Material no longer exists"));active(m);var l=byId.get(e.getValue().lineId());if(!Objects.equals(l.unit,m.getUnit()))throw invalid("Material unit changed since purchasing: "+l.materialName);decimal(m.getQuantityInStock().add(e.getValue().quantity()),3,16,true);locked.put(e.getKey(),m);
  }
  var receipt=new PurchaseReceipt();receipt.purchaseOrder=p;receipt.reference=reference;receipt.notes=notes;receipt.receivedBy=text(actor,255);receipt.receivedAt=LocalDateTime.now();receipts.saveAndFlush(receipt);
  for(var e:selected.entrySet()){
   var m=locked.get(e.getKey());var l=byId.get(e.getValue().lineId());var qty=e.getValue().quantity();m.setQuantityInStock(m.getQuantityInStock().add(qty));materials.save(m);
   var movement=new StockMovement();movement.setMaterial(m);movement.setMovementType("STOCK_IN");movement.setQuantity(qty);movement.setMovementDate(receipt.receivedAt);movement.setRemarks("PO-"+String.format("%04d",id)+" / GRN-"+String.format("%04d",receipt.id)+" / "+reference);movements.saveAndFlush(movement);
   l.receivedQuantity=l.receivedQuantity.add(qty);lines.save(l);var rl=new PurchaseReceiptLine();rl.receipt=receipt;rl.orderLine=l;rl.movement=movement;rl.quantity=qty;receiptLines.save(rl);
  }
  p.status=ls.stream().allMatch(l->remaining(l).signum()==0)?"RECEIVED":"PARTIALLY_RECEIVED";orders.saveAndFlush(p);return view(p);
 }
}
