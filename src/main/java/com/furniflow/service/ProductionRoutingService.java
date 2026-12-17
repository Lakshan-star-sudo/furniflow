package com.furniflow.service;
import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
@Service
public class ProductionRoutingService {
    private final ProductionRoutingRepository routes;
    private final ProductRepository products;
    public ProductionRoutingService(ProductionRoutingRepository routes, ProductRepository products){this.routes=routes;this.products=products;}
    public record Routing(Long productId,List<String> operations) {}
    public static List<String> validate(List<String> input){
        if(input==null||input.isEmpty()||input.size()>20) throw new IllegalArgumentException("Define 1 to 20 manufacturing operations");
        List<String> clean=new ArrayList<>(); Set<String> seen=new HashSet<>();
        for(String raw:input){
            if(raw==null||raw.isBlank()||raw.strip().length()>120||raw.contains("\n")||raw.contains("\r")||FinalQualityRules.isFinal(raw)) throw new IllegalArgumentException("Use a valid manufacturing operation name; final QA is automatic");
            String name=raw.strip(); if(!seen.add(name.toLowerCase(Locale.ROOT))) throw new IllegalArgumentException("Duplicate operation: "+name);
            clean.add(name);
        } return List.copyOf(clean);
    }
    @Transactional(readOnly=true)
    public Routing get(Long id){return new Routing(id,routes.findById(id).map(r->List.of(r.getOperations().split("\n"))).orElse(List.of()));}
    @Transactional
    public Routing save(Long id,List<String> names){
        var product=products.findByIdForUpdate(id).orElseThrow(()->new IllegalArgumentException("Product not found"));
        if(product.getProductType()!=ProductType.MANUFACTURED) throw new IllegalArgumentException("Only manufactured products have production routings");
        var cleaned=validate(names); var route=new ProductionRouting(); route.setProductId(id); route.setOperations(String.join("\n",cleaned)); routes.save(route); return new Routing(id,cleaned);
    }
    public List<String> required(Long id){var names=get(id).operations(); if(names.isEmpty()) throw new IllegalArgumentException("Configure a production routing for "+products.findById(id).map(Product::getProductName).orElse("product #"+id)+" before planning"); return validate(names);}
}
