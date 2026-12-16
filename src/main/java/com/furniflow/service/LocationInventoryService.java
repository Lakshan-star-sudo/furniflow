package com.furniflow.service;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import org.springframework.security.core.context.SecurityContextHolder;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class LocationInventoryService {
 public static final String UNALLOCATED="UNALLOCATED";
 @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
 private final ProductRepository products; private final LocationBalanceRepository balances;
 private final StockReservationRepository reservations; private final InventoryEventRepository events;
 private final ShowroomRepository showrooms; private final WarehouseRepository warehouses;
 private final OrderRepository orders; private final OrderProductRepository lines;
 private final OrderLifecycleService lifecycle; private final ProductStockMovementService movements;
 private final InvoiceRepository invoices; private final DeliveryRepository deliveries; private final WorkOrderRepository workOrders;
 public LocationInventoryService(ProductRepository products,LocationBalanceRepository balances,StockReservationRepository reservations,InventoryEventRepository events,ShowroomRepository showrooms,WarehouseRepository warehouses,OrderRepository orders,OrderProductRepository lines,OrderLifecycleService lifecycle,ProductStockMovementService movements,InvoiceRepository invoices,DeliveryRepository deliveries,WorkOrderRepository workOrders){this.products=products;this.balances=balances;this.reservations=reservations;this.events=events;this.showrooms=showrooms;this.warehouses=warehouses;this.orders=orders;this.lines=lines;this.lifecycle=lifecycle;this.movements=movements;this.invoices=invoices;this.deliveries=deliveries;this.workOrders=workOrders;}
 public record Location(String key,String label){}
 public record Balance(Long productId,String productName,String locationKey,int physical,int reserved,int available){}
 public record Reservation(Long orderId,Long productId,String productName,String locationKey,int quantity,String status){}
 public record OrderOption(Long orderId,String customer,String status,String showroomKey,String showroomName){}
 public record Snapshot(List<Location> locations,List<Balance> balances,List<Reservation> reservations,List<OrderOption> orders){}
 private Product lock(Long id){if(id==null)throw new IllegalArgumentException("Select a product");var product=products.findByIdForUpdate(id).orElseThrow(()->new IllegalArgumentException("Product not found"));if(em!=null){em.flush();em.refresh(product,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);}return product;}
 private String showroomKey(Order order){return "SHOWROOM:"+order.getShowroom().getShowroomId();}
 private void validateLocation(String key){
  if(UNALLOCATED.equals(key))return;
  if(key==null||!key.matches("(SHOWROOM|WAREHOUSE):[1-9][0-9]*"))throw new IllegalArgumentException("Select a valid stock location");
  Long id;try{id=Long.valueOf(key.split(":")[1]);}catch(NumberFormatException e){throw new IllegalArgumentException("Invalid location ID");}
  boolean active;
  if(key.startsWith("SHOWROOM:")){var row=showrooms.findByIdForUpdate(id).orElseThrow(()->new IllegalArgumentException("Showroom not found"));if(em!=null)em.refresh(row,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);active="ACTIVE".equals(row.getStatus());}
  else{var row=warehouses.findByIdForUpdate(id).orElseThrow(()->new IllegalArgumentException("Warehouse not found"));if(em!=null)em.refresh(row,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);active="ACTIVE".equals(row.getStatus());}
  if(!active)throw new IllegalArgumentException("Stock location must be active");
 }
 private int physical(Product p,String loc){
  if(UNALLOCATED.equals(loc))return Math.toIntExact((long)p.getStockQuantity()-balances.findByProduct_ProductId(p.getProductId()).stream().mapToLong(b->b.quantity).sum());
  return balances.findByProduct_ProductIdAndLocationKey(p.getProductId(),loc).map(b->b.quantity).orElse(0);
 }
 private int reserved(Product p,String loc){return Math.toIntExact(reservations.findByProduct_ProductIdAndStatus(p.getProductId(),"ACTIVE").stream().filter(r->loc.equals(r.locationKey)).mapToLong(r->r.quantity).sum());}
 static int available(int physical,int reserved){if(physical<0||reserved<0||reserved>physical)throw new IllegalArgumentException("Inventory mismatch; administrator must review balances");return physical-reserved;}
 private int available(Product p,String loc){return available(physical(p,loc),reserved(p,loc));}
 private void change(Product p,String loc,int delta){if(UNALLOCATED.equals(loc))return;var b=balances.findByProduct_ProductIdAndLocationKey(p.getProductId(),loc).orElseGet(()->{var n=new LocationBalance();n.product=p;n.locationKey=loc;return n;});b.quantity=Math.addExact(b.quantity,delta);if(b.quantity<0)throw new IllegalArgumentException("Insufficient location stock");balances.saveAndFlush(b);}
 private void event(Product p,Long order,String source,String target,int qty,String action,String notes){var e=new InventoryEvent();e.productId=p.getProductId();e.orderId=order;e.sourceLocation=source;e.targetLocation=target;e.quantity=qty;e.action=action;e.recordedAt=LocalDateTime.now();var a=SecurityContextHolder.getContext().getAuthentication();e.actor=a==null?"system":a.getName();e.notes=notes;events.save(e);}
 private TreeMap<Long,Integer> quantities(List<OrderProduct> rows){var result=new TreeMap<Long,Integer>();for(var row:rows){if(row.getProduct()==null||row.getQuantity()==null||row.getQuantity()<=0)throw new IllegalArgumentException("Invalid order quantity");result.merge(row.getProduct().getProductId(),row.getQuantity(),Math::addExact);}if(result.isEmpty())throw new IllegalArgumentException("Order has no furniture");return result;}
 @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
 public Snapshot snapshot(){var locs=new ArrayList<Location>();locs.add(new Location(UNALLOCATED,"Unallocated / location not verified"));showrooms.findAll().forEach(s->locs.add(new Location("SHOWROOM:"+s.getShowroomId(),s.getShowroomName())));warehouses.findAll().forEach(s->locs.add(new Location("WAREHOUSE:"+s.getWarehouseId(),s.getWarehouseName())));var bs=new ArrayList<Balance>();var rs=new ArrayList<Reservation>();for(var p:products.findAll()){for(var l:locs){int n=physical(p,l.key()),r=reserved(p,l.key());if(n!=0||r!=0||UNALLOCATED.equals(l.key()))bs.add(new Balance(p.getProductId(),p.getProductName(),l.key(),n,r,n-r));}for(var r:reservations.findByProduct_ProductIdAndStatus(p.getProductId(),"ACTIVE"))rs.add(new Reservation(r.order.getOrderId(),p.getProductId(),p.getProductName(),r.locationKey,r.quantity,r.status));}var os=orders.findAll().stream().filter(o->OrderLifecycleService.confirmed(o)&&!"IN_TRANSIT".equals(o.getStatus())).map(o->new OrderOption(o.getOrderId(),o.getCustomer().getName(),o.getStatus(),showroomKey(o),o.getShowroom().getShowroomName())).toList();return new Snapshot(locs,bs,rs,os);}
 @Transactional(readOnly=true) public List<InventoryEvent> history(){return events.findTop100ByOrderByIdDesc();}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void transfer(Long productId,String from,String to,int quantity,String notes){if(quantity<=0||from==null||to==null||Objects.equals(from,to))throw new IllegalArgumentException("Choose different locations and positive quantity");if(notes!=null&&notes.length()>500)throw new IllegalArgumentException("Notes too long");for(String location:new TreeSet<>(List.of(from,to)))validateLocation(location);if(UNALLOCATED.equals(to))throw new IllegalArgumentException("Choose a verified destination location");var p=lock(productId);if(available(p,from)<quantity)throw new IllegalArgumentException("Insufficient unreserved stock at source");change(p,from,-quantity);change(p,to,quantity);event(p,null,from,to,quantity,"TRANSFER",notes);}
 // Called within the same order-locked transaction as physical production receipt.
 @Transactional(propagation=Propagation.MANDATORY)
 public void reserveReceipt(Order order,Long productId,int qty){var p=lock(productId);if(qty<=0||available(p,UNALLOCATED)<qty)throw new IllegalArgumentException("Receipt reservation exceeds available stock");var r=reservations.findByOrder_OrderIdAndProduct_ProductId(order.getOrderId(),productId).orElseGet(StockReservation::new);if("ACTIVE".equals(r.status)&&!UNALLOCATED.equals(r.locationKey))throw new IllegalArgumentException("Existing reservation must be reviewed before an additional receipt");if(r.status!=null&&!"ACTIVE".equals(r.status)&&!"RELEASED".equals(r.status))throw new IllegalArgumentException("Order already fulfilled");r.quantity=Math.addExact("ACTIVE".equals(r.status)?r.quantity:0,qty);r.order=order;r.product=p;r.locationKey=UNALLOCATED;r.status="ACTIVE";reservations.saveAndFlush(r);event(p,order.getOrderId(),null,UNALLOCATED,qty,"RESERVE_RECEIPT",null);}
 // Confirmed resale stock already at the showroom is reserved automatically when possible.
 // If short, keep the order confirmed (backorder); never invent a location or reduce stock.
 @Transactional(propagation=Propagation.MANDATORY)
 public void reserveAvailableResale(Order order){
  var all=lines.findByOrderOrderId(order.getOrderId());if(all.isEmpty())throw new IllegalArgumentException("Order has no furniture");
  var resale=all.stream().filter(l->l.getProduct()!=null&&l.getProduct().getProductType()==ProductType.RESALE).toList();
  String loc=showroomKey(order);validateLocation(loc);if(resale.isEmpty())return;
  var required=quantities(resale);var locked=new TreeMap<Long,Product>();for(var id:required.keySet())locked.put(id,lock(id));
  for(var q:required.entrySet())if(available(locked.get(q.getKey()),loc)<q.getValue())return;
  for(var q:required.entrySet()){var p=locked.get(q.getKey());var r=reservations.findByOrder_OrderIdAndProduct_ProductId(order.getOrderId(),q.getKey()).orElseGet(StockReservation::new);if(r.status!=null)throw new IllegalArgumentException("Existing reservation requires review");r.order=order;r.product=p;r.locationKey=loc;r.quantity=q.getValue();r.status="ACTIVE";reservations.saveAndFlush(r);event(p,order.getOrderId(),null,loc,r.quantity,"RESERVE", "Automatic confirmation allocation");}
 }
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void reserve(Long orderId){var order=lifecycle.lock(orderId);if(!OrderLifecycleService.confirmed(order)||"IN_TRANSIT".equals(order.getStatus()))throw new IllegalArgumentException("Order must be confirmed and not dispatched");var rows=lines.findByOrderOrderId(orderId);if(!lifecycle.manufacturingReady(order,rows))throw new IllegalArgumentException("Complete QA and finished-goods receipt first");String dest=showroomKey(order);validateLocation(dest);for(var q:quantities(rows).entrySet()){var p=lock(q.getKey());var r=reservations.findByOrder_OrderIdAndProduct_ProductId(orderId,q.getKey()).orElseGet(StockReservation::new);int old="ACTIVE".equals(r.status)?r.quantity:0;if(old>q.getValue()||"CONSUMED".equals(r.status))throw new IllegalArgumentException("Reservation history requires review");if(old>0&&UNALLOCATED.equals(r.locationKey)){var auth=SecurityContextHolder.getContext().getAuthentication();if(auth==null||auth.getAuthorities().stream().noneMatch(a->Set.of("ROLE_ADMIN","ROLE_PRODUCTION_MANAGER").contains(a.getAuthority())))throw new org.springframework.security.access.AccessDeniedException("Production manager must confirm physical transfer of manufactured stock to the showroom");if(physical(p,UNALLOCATED)<reserved(p,UNALLOCATED))throw new IllegalArgumentException("Unallocated stock mismatch");change(p,dest,old);event(p,orderId,UNALLOCATED,dest,old,"RESERVED_TRANSFER", "Physical handover to fulfillment showroom confirmed");}else if(old>0&&!dest.equals(r.locationKey))throw new IllegalArgumentException("Reservation is at another location");int extra=q.getValue()-old;if(available(p,dest)-((old>0&&UNALLOCATED.equals(r.locationKey))?old:0)<extra)throw new IllegalArgumentException("Insufficient available "+p.getProductName()+" at fulfillment showroom; transfer physical stock first");r.order=order;r.product=p;r.locationKey=dest;r.quantity=q.getValue();r.status="ACTIVE";reservations.saveAndFlush(r);if(extra>0)event(p,orderId,null,dest,extra,"RESERVE",null);}}
 @Transactional(propagation=Propagation.MANDATORY)
 public void consume(Order order,Map<Long,Integer> quantities,String reason){String loc=showroomKey(order);validateLocation(loc);for(var q:new TreeMap<>(quantities).entrySet()){var p=lock(q.getKey());var r=reservations.findByOrder_OrderIdAndProduct_ProductId(order.getOrderId(),q.getKey()).orElseThrow(()->new IllegalArgumentException("Reserve furniture at the fulfillment showroom before collection or dispatch"));if(!"ACTIVE".equals(r.status)||!loc.equals(r.locationKey)||r.quantity!=q.getValue())throw new IllegalArgumentException("Order reservation is incomplete or at the wrong location");available(p,loc);change(p,loc,-q.getValue());r.status="CONSUMED";reservations.saveAndFlush(r);var movement=new ProductStockMovement();movement.setMovementType("STOCK_OUT");movement.setQuantity(q.getValue());movement.setRemarks(reason+" / "+loc);movements.createStockMovement(p.getProductId(),movement);event(p,order.getOrderId(),loc,null,q.getValue(),"FULFILL",reason);}}
 @Transactional(isolation=Isolation.READ_COMMITTED)
 public void cancel(Long id){var order=lifecycle.lock(id);if(!"CONFIRMED".equals(order.getStatus())||workOrders.findByOrder_OrderId(id).size()>0||deliveries.existsByOrder_OrderId(id)||invoices.findByOrder_OrderId(id).isPresent())throw new IllegalArgumentException("Only confirmed orders without production, invoices or delivery records can be cancelled here");var rows=reservations.findByOrder_OrderId(id).stream().sorted(Comparator.comparing(r->r.product.getProductId())).toList();for(var r:rows){var p=lock(r.product.getProductId());if("ACTIVE".equals(r.status)){r.status="RELEASED";reservations.saveAndFlush(r);event(p,id,r.locationKey,null,r.quantity,"RELEASE", "Order cancelled");}}order.setStatus("CANCELLED");orders.save(order);}
}
