package com.furniflow.controller;
import com.furniflow.service.PurchasingService;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.util.List;
@RestController @RequestMapping("/api/purchasing")
public class PurchasingController {
 private final PurchasingService service;
 public PurchasingController(PurchasingService service){this.service=service;}
 @GetMapping("/orders") public List<PurchasingService.View> orders(){return service.list();}
 @GetMapping("/options") public PurchasingService.Options options(){return service.options();}
 @GetMapping("/suggestions") public List<PurchasingService.Suggestion> suggestions(@RequestParam(required=false) Long workOrderId){return service.suggestions(workOrderId);}
 @PostMapping("/orders") public PurchasingService.View create(@RequestBody PurchasingService.Create request,Principal actor){return service.create(request,actor.getName());}
 @PostMapping("/orders/{id}/approve") public PurchasingService.View approve(@PathVariable Long id,Principal actor){return service.approve(id,actor.getName());}
 @PostMapping("/orders/{id}/cancel") public PurchasingService.View cancel(@PathVariable Long id,Principal actor){return service.cancel(id,actor.getName());}
 @PostMapping("/orders/{id}/receipts") public PurchasingService.View receive(@PathVariable Long id,@RequestBody PurchasingService.Receive request,Principal actor){return service.receive(id,request,actor.getName());}
}
