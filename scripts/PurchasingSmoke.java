// Standalone service-logic smoke test; run with compiled project dependencies or framework stubs.
// Not a replacement for Spring/JPA integration or concurrency tests.
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import com.furniflow.service.*;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.util.*;
class PurchasingSmoke {
 interface Call {Object call(String method,Object[] args);}
 static <T>T fake(Class<T> t,Call fn){return t.cast(Proxy.newProxyInstance(t.getClassLoader(),new Class[]{t},(p,m,a)->fn.call(m.getName(),a==null?new Object[0]:a)));}
 static BigDecimal bd(String n){return new BigDecimal(n);}
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static void reject(Runnable r){try{r.run();throw new AssertionError("Expected rejection");}catch(IllegalArgumentException ok){}}
 public static void main(String[] args){
  var supplier=new Supplier();supplier.setSupplierId(1L);supplier.setSupplierName("Supplier");
  var mat=new Material();mat.setMaterialId(2L);mat.setMaterialName("Timber");mat.setUnit("kg");mat.setStatus("ACTIVE");mat.setQuantityInStock(bd("5.000"));mat.setUnitCost(bd("500.00"));mat.setMinimumStockLevel(bd("15.000"));
  List<PurchaseOrder> os=new ArrayList<>();List<PurchaseOrderLine> ls=new ArrayList<>();List<PurchaseReceipt> rs=new ArrayList<>();List<PurchaseReceiptLine> rls=new ArrayList<>();List<StockMovement> ms=new ArrayList<>();
  var or=fake(PurchaseOrderRepository.class,(m,a)->switch(m){case "lock"->os.stream().filter(p->p.id.equals(a[0])).findFirst();case "saveAndFlush","save"->{var p=(PurchaseOrder)a[0];if(p.id==null){p.id=1L;os.add(p);}yield p;}case "findAllByOrderByIdDesc"->os;default->throw new AssertionError(m);});
  var lr=fake(PurchaseOrderLineRepository.class,(m,a)->switch(m){case "findByPurchaseOrder_IdOrderByIdAsc"->ls;case "openLines"->ls.stream().filter(l->Set.of("APPROVED","PARTIALLY_RECEIVED").contains(l.purchaseOrder.status)).toList();case "saveAllAndFlush"->{for(Object o:(Iterable<?>)a[0]){var l=(PurchaseOrderLine)o;l.id=(long)ls.size()+1;ls.add(l);}yield ls;}case "save"->a[0];default->throw new AssertionError(m);});
  var rr=fake(PurchaseReceiptRepository.class,(m,a)->switch(m){case "findByPurchaseOrder_IdOrderByIdAsc"->rs;case "existsByPurchaseOrder_IdAndReference"->rs.stream().anyMatch(r->r.reference.equals(a[1]));case "saveAndFlush"->{var r=(PurchaseReceipt)a[0];r.id=(long)rs.size()+1;rs.add(r);yield r;}default->throw new AssertionError(m);});
  var rlr=fake(PurchaseReceiptLineRepository.class,(m,a)->switch(m){case "findByReceipt_IdOrderByIdAsc"->rls.stream().filter(l->l.receipt.id.equals(a[0])).toList();case "save"->{rls.add((PurchaseReceiptLine)a[0]);yield a[0];}default->throw new AssertionError(m);});
  var sr=fake(SupplierRepository.class,(m,a)->switch(m){case "findById"->Optional.of(supplier);default->throw new AssertionError(m);});
  var mr=fake(MaterialRepository.class,(m,a)->switch(m){case "findById","findByIdForUpdate"->Optional.of(mat);case "findLowStockMaterials"->List.of(mat);case "save"->a[0];default->throw new AssertionError(m);});
  var sm=fake(StockMovementRepository.class,(m,a)->switch(m){case "saveAndFlush"->{var x=(StockMovement)a[0];x.setMovementId((long)ms.size()+1);ms.add(x);yield x;}default->throw new AssertionError(m);});
  var svc=new PurchasingService(or,lr,rr,rlr,sr,mr,null,sm,null);
  check(svc.suggestions(null).get(0).suggestedQuantity().compareTo(bd("10"))==0,"minimum stock suggestion");
  var d=svc.create(new PurchasingService.Create(1L,null,null,"test",List.of(new PurchasingService.LineInput(2L,bd("10"),bd("500")))),"manager");check(d.status().equals("DRAFT")&&d.total().compareTo(bd("5000"))==0&&ms.isEmpty(),"draft total and no stock movement");
  var first=new PurchasingService.Receive("DN1","",List.of(new PurchasingService.ReceiveLine(1L,bd("4.125"))));
  reject(()->svc.receive(1L,first,"manager"));svc.approve(1L,"admin");check(ms.isEmpty(),"approval no stock");check(svc.suggestions(null).get(0).suggestedQuantity().signum()==0,"open purchase considered");
  var p=svc.receive(1L,first,"manager");check(p.status().equals("PARTIALLY_RECEIVED")&&mat.getQuantityInStock().equals(bd("9.125"))&&p.receipts().get(0).lines().get(0).movementId()==1L,"partial receipt and history");
  reject(()->svc.receive(1L,first,"manager"));reject(()->svc.receive(1L,new PurchasingService.Receive("DN2","",List.of(new PurchasingService.ReceiveLine(1L,bd("6")))),"manager"));reject(()->svc.cancel(1L,"admin"));check(ms.size()==1&&mat.getQuantityInStock().equals(bd("9.125")),"invalid actions do not mutate stock");
  var full=svc.receive(1L,new PurchasingService.Receive("DN2","",List.of(new PurchasingService.ReceiveLine(1L,bd("5.875")))),"manager");check(full.status().equals("RECEIVED")&&mat.getQuantityInStock().equals(bd("15.000"))&&ms.size()==2&&full.receipts().size()==2,"final receipt");
  reject(()->svc.receive(1L,new PurchasingService.Receive("DN3","",List.of(new PurchasingService.ReceiveLine(1L,bd("1")))),"manager"));
  System.out.println("PASS: draft, approval, low-stock suggestions, partial receipts, duplicate and over-receipt rejection, final receipt, stock ledger and receipt history.");
 }
}
