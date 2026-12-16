package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Issues a work order's entire BOM exactly once and records matching STOCK_OUT ledger entries. */
@Service
public class MaterialIssueService {
    public record Line(Long materialId, String materialName, String unit,
                       BigDecimal required, BigDecimal available, BigDecimal shortage) {}
    public record Preview(Long workOrderId, Long orderId, String workOrderStatus,
                          boolean issued, Long issueId, boolean ready, List<Long> missingBomProductIds,
                          List<Line> materials) {}
    public record Issued(Long issueId, Long workOrderId, LocalDateTime issuedAt, List<Line> materials) {}

    private final WorkOrderRepository workOrders;
    private final WorkOrderItemRepository workItems;
    private final BomItemRepository bom;
    private final MaterialRepository materials;
    private final MaterialIssueRepository issues;
    private final StockMovementRepository movements;

    public MaterialIssueService(WorkOrderRepository w, WorkOrderItemRepository wi,
            BomItemRepository b, MaterialRepository m, MaterialIssueRepository i,
            StockMovementRepository sm) {
        workOrders=w;workItems=wi;bom=b;materials=m;issues=i;movements=sm;
    }

    private WorkOrder requireWorkOrder(Long id){
        return workOrders.findById(id).orElseThrow(()->new IllegalArgumentException("Work order not found: " + id));
    }
    private static boolean allowedStatus(String status){
        return "PENDING".equals(status)||"IN_PROGRESS".equals(status);
    }
    private record Requirement(Map<Long, BigDecimal> quantities, Map<Long,Material> materialMap,
                               List<Long> missing) {}

    private Requirement required(WorkOrder workOrder){
        Map<Long,BigDecimal> required=new TreeMap<>();
        Map<Long,Material> materialMap=new HashMap<>();
        Set<Long> missing=new TreeSet<>();
        List<WorkOrderItem> items=workItems.findByWorkOrder_WorkOrderId(workOrder.getWorkOrderId());
        if(items.isEmpty()) throw new IllegalArgumentException("Work order has no manufacturing items");
        for(WorkOrderItem item:items){
            if(item.getQuantity()==null||item.getQuantity()<=0)
                throw new IllegalArgumentException("Work order contains an invalid quantity");
            Product product=item.getOrderProduct().getProduct();
            if(product.getProductType()!=ProductType.MANUFACTURED)
                throw new IllegalArgumentException("Work order contains a resale product");
            List<BomItem> recipe=bom.findByProductProductIdOrderByBomItemIdAsc(product.getProductId());
            if(recipe.isEmpty()) missing.add(product.getProductId());
            for(BomItem line:recipe){
                if(line.getQuantityPerUnit()==null||line.getQuantityPerUnit().signum()<=0)
                    throw new IllegalArgumentException("BOM contains an invalid material quantity");
                Material mat=line.getMaterial();Long id=mat.getMaterialId();
                materialMap.put(id,mat);
                required.merge(id,line.getQuantityPerUnit().multiply(BigDecimal.valueOf(item.getQuantity())),BigDecimal::add);
            }
        }
        return new Requirement(required,materialMap,new ArrayList<>(missing));
    }

    private List<Line> previewLines(Requirement r){
        List<Line> result=new ArrayList<>();
        for(var entry:r.quantities.entrySet()){
            Material material=r.materialMap.get(entry.getKey());
            BigDecimal available=material.getQuantityInStock()==null?BigDecimal.ZERO:material.getQuantityInStock();
            result.add(new Line(entry.getKey(),material.getMaterialName(),material.getUnit(),
                entry.getValue(),available,entry.getValue().subtract(available).max(BigDecimal.ZERO)));
        }
        return result;
    }

    @Transactional(readOnly=true)
    public Preview preview(Long id){
        WorkOrder wo=requireWorkOrder(id);
        Optional<MaterialIssue> existing=issues.findByWorkOrderWorkOrderId(id);
        if(existing.isPresent()){
            MaterialIssue issued=existing.get();
            List<Line> issuedLines=movements.findByMaterialIssueIssueIdOrderByMovementIdAsc(issued.getIssueId())
                .stream().map(m->new Line(m.getMaterial().getMaterialId(),m.getMaterial().getMaterialName(),
                    m.getMaterial().getUnit(),m.getQuantity(),m.getMaterial().getQuantityInStock(),BigDecimal.ZERO)).toList();
            return new Preview(id,wo.getOrder().getOrderId(),wo.getStatus(),true,issued.getIssueId(),false,
                List.of(),issuedLines);
        }
        if(movements.existsByWorkOrderItemWorkOrderWorkOrderIdAndMovementType(id,"STOCK_OUT"))
            throw new IllegalArgumentException("This work order has legacy material issues. Reconcile existing stock movements before BOM issuing");
        Requirement r=required(wo);
        List<Line> lines=previewLines(r);
        boolean ready=allowedStatus(wo.getStatus())&&r.missing.isEmpty()&&!lines.isEmpty()&&
            lines.stream().allMatch(line->line.shortage().signum()==0);
        return new Preview(id,wo.getOrder().getOrderId(),wo.getStatus(),false,null,ready,r.missing,lines);
    }

    @Transactional
    public Issued issue(Long id){
        // Lock the work order first to serialize simultaneous issue requests for the same work order.
        WorkOrder workOrder=workOrders.findByIdForUpdate(id)
            .orElseThrow(()->new IllegalArgumentException("Work order not found: " + id));
        if(issues.existsByWorkOrderWorkOrderId(id))
            throw new IllegalArgumentException("Materials have already been issued for this work order");
        // Legacy work-order-item STOCK_OUT records may already have consumed materials.
        // Refuse a second BOM issue rather than silently deducting stock again.
        if(movements.existsByWorkOrderItemWorkOrderWorkOrderIdAndMovementType(id,"STOCK_OUT"))
            throw new IllegalArgumentException("Legacy material issues exist for this work order. Reconcile its stock history before using BOM issue");
        if(!allowedStatus(workOrder.getStatus()))
            throw new IllegalArgumentException("Work order must be pending or in progress before materials can be issued");
        Requirement requirement=required(workOrder);
        if(!requirement.missing.isEmpty())
            throw new IllegalArgumentException("Missing BOM for product ID(s): "+requirement.missing);
        if(requirement.quantities.isEmpty())
            throw new IllegalArgumentException("No BOM materials available to issue");

        // Consistent lock ordering reduces deadlock risk when orders share raw materials.
        Map<Long,Material> locked=new TreeMap<>();
        for(Long materialId:requirement.quantities.keySet()){
            Material mat=materials.findByIdForUpdate(materialId)
                .orElseThrow(()->new IllegalArgumentException("Material not found: "+materialId));
            if(mat.getQuantityInStock()==null||mat.getQuantityInStock().compareTo(requirement.quantities.get(materialId))<0)
                throw new IllegalArgumentException("Insufficient stock for "+mat.getMaterialName()
                    +": required "+requirement.quantities.get(materialId)+", available "+mat.getQuantityInStock());
            locked.put(materialId,mat);
        }
        // No updates occur until every material has been checked. Rollback is provided by @Transactional.
        MaterialIssue issue=new MaterialIssue();issue.setWorkOrder(workOrder);
        issue.setIssuedAt(LocalDateTime.now());issues.saveAndFlush(issue);
        List<Line> output=new ArrayList<>();
        for(var entry:requirement.quantities.entrySet()){
            Material material=locked.get(entry.getKey());
            BigDecimal after=material.getQuantityInStock().subtract(entry.getValue());
            material.setQuantityInStock(after);materials.save(material);
            StockMovement movement=new StockMovement();movement.setMaterial(material);
            movement.setMaterialIssue(issue);movement.setMovementType("STOCK_OUT");
            movement.setQuantity(entry.getValue());movement.setMovementDate(issue.getIssuedAt());
            movement.setRemarks("BOM material issue for work order WO-"+String.format("%04d",id));
            movements.save(movement);
            output.add(new Line(material.getMaterialId(),material.getMaterialName(),material.getUnit(),
                entry.getValue(),after,BigDecimal.ZERO));
        }
        return new Issued(issue.getIssueId(),id,issue.getIssuedAt(),output);
    }
}
