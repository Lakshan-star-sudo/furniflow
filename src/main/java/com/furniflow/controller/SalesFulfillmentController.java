package com.furniflow.controller;
import com.furniflow.service.SalesFulfillmentService;
import org.springframework.web.bind.annotation.*;
import java.math.BigDecimal;
import java.security.Principal;
@RestController @RequestMapping("/api/sales-orders")
public class SalesFulfillmentController {
    private final SalesFulfillmentService service;
    public SalesFulfillmentController(SalesFulfillmentService service){this.service=service;}
    public record CollectionRequest(String notes){}
    public record AdvanceRequest(BigDecimal amount,String paymentMethod){}
    @PostMapping("/{id}/collect") public SalesFulfillmentService.CollectionResult collect(@PathVariable Long id,@RequestBody CollectionRequest request,Principal principal){return service.collect(id,request.notes(),principal.getName());}
    @PostMapping("/{id}/advance") public SalesFulfillmentService.AdvanceResult advance(@PathVariable Long id,@RequestBody AdvanceRequest request){return service.advance(id,request.amount(),request.paymentMethod());}
}
