package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.*;

@Service
public class BomService {
    public record BomInput(Long materialId, BigDecimal quantityPerUnit) {}
    public record BomLine(Long materialId, String materialName, String unit, BigDecimal quantityPerUnit) {}
    public record NeedLine(Long materialId, String materialName, String unit,
                           BigDecimal required, BigDecimal available, BigDecimal shortage) {}
    public record Requirements(Long productId, String productName, int quantity,
                               boolean bomDefined, boolean sufficient, List<NeedLine> materials) {}
    public record OrderRequirements(Long orderId, boolean allBomsDefined, boolean sufficient,
                                    List<Long> missingBomProductIds, List<NeedLine> materials) {}

    private final BomItemRepository bomRepository;
    private final ProductRepository products;
    private final MaterialRepository materials;
    private final OrderProductRepository orderProducts;
    private final OrderRepository orders;

    public BomService(BomItemRepository b, ProductRepository p, MaterialRepository m,
                      OrderProductRepository op, OrderRepository o) {
        bomRepository=b; products=p; materials=m; orderProducts=op; orders=o;
    }

    @Transactional(readOnly = true)
    public List<BomLine> getBom(Long productId) {
        requireProduct(productId);
        return bomRepository.findByProductProductIdOrderByBomItemIdAsc(productId).stream()
            .map(i -> new BomLine(i.getMaterial().getMaterialId(), i.getMaterial().getMaterialName(),
                    i.getMaterial().getUnit(), i.getQuantityPerUnit())).toList();
    }

    @Transactional
    public List<BomLine> replaceBom(Long productId, List<BomInput> inputs) {
        Product product=requireProduct(productId);
        if(product.getProductType() != ProductType.MANUFACTURED)
            throw new IllegalArgumentException("BOMs can only be assigned to manufactured products");
        if(inputs == null || inputs.isEmpty())
            throw new IllegalArgumentException("A BOM must contain at least one raw material");
        Set<Long> unique=new HashSet<>();
        List<BomItem> newItems=new ArrayList<>();
        for(BomInput input : inputs) {
            if(input == null || input.materialId() == null || input.quantityPerUnit() == null ||
                    input.quantityPerUnit().signum() <= 0 || input.quantityPerUnit().scale() > 3)
                throw new IllegalArgumentException("Each BOM line needs a material and a positive quantity (up to 3 decimal places)");
            if(!unique.add(input.materialId()))
                throw new IllegalArgumentException("A raw material can appear only once in a product BOM");
            Material material=materials.findById(input.materialId())
                .orElseThrow(() -> new IllegalArgumentException("Material not found: " + input.materialId()));
            BomItem item=new BomItem(); item.setProduct(product); item.setMaterial(material);
            item.setQuantityPerUnit(input.quantityPerUnit()); newItems.add(item);
        }
        bomRepository.deleteByProductProductId(productId);
        bomRepository.flush();
        bomRepository.saveAll(newItems);
        return getBom(productId);
    }

    @Transactional(readOnly = true)
    public Requirements requirements(Long productId, int quantity) {
        if(quantity <= 0) throw new IllegalArgumentException("Quantity must be greater than zero");
        Product product=requireProduct(productId);
        if(product.getProductType() != ProductType.MANUFACTURED)
            throw new IllegalArgumentException("Only manufactured products have BOM requirements");
        List<BomItem> items=bomRepository.findByProductProductIdOrderByBomItemIdAsc(productId);
        List<NeedLine> lines=items.stream().map(i -> needLine(i.getMaterial(),
            i.getQuantityPerUnit().multiply(BigDecimal.valueOf(quantity)))).toList();
        return new Requirements(productId, product.getProductName(), quantity, !items.isEmpty(),
                !items.isEmpty() && lines.stream().allMatch(l -> l.shortage().signum()==0), lines);
    }

    @Transactional(readOnly = true)
    public OrderRequirements orderRequirements(Long orderId) {
        if(!orders.existsById(orderId)) throw new IllegalArgumentException("Order not found: " + orderId);
        Map<Long, BigDecimal> totals=new TreeMap<>();
        Map<Long, Material> materialById=new HashMap<>();
        Set<Long> missing=new TreeSet<>();
        for(OrderProduct line : orderProducts.findByOrderOrderId(orderId)) {
            Product product=line.getProduct();
            if(product.getProductType() != ProductType.MANUFACTURED) continue;
            if(line.getQuantity() == null || line.getQuantity() <= 0)
                throw new IllegalArgumentException("Order contains an invalid manufacturing quantity");
            List<BomItem> bom=bomRepository.findByProductProductIdOrderByBomItemIdAsc(product.getProductId());
            if(bom.isEmpty()) missing.add(product.getProductId());
            for(BomItem item:bom) {
                Long id=item.getMaterial().getMaterialId();
                materialById.put(id,item.getMaterial());
                totals.merge(id,item.getQuantityPerUnit().multiply(BigDecimal.valueOf(line.getQuantity())),BigDecimal::add);
            }
        }
        List<NeedLine> needs=totals.entrySet().stream()
            .map(e -> needLine(materialById.get(e.getKey()),e.getValue())).toList();
        return new OrderRequirements(orderId, missing.isEmpty(),missing.isEmpty()&&needs.stream().allMatch(n -> n.shortage().signum()==0),
            new ArrayList<>(missing),needs);
    }

    private Product requireProduct(Long id) {
        return products.findById(id).orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));
    }
    private NeedLine needLine(Material material, BigDecimal required) {
        BigDecimal available=material.getQuantityInStock()==null?BigDecimal.ZERO:material.getQuantityInStock();
        BigDecimal shortage=required.subtract(available).max(BigDecimal.ZERO);
        return new NeedLine(material.getMaterialId(),material.getMaterialName(),material.getUnit(),
            required,available,shortage);
    }
}
