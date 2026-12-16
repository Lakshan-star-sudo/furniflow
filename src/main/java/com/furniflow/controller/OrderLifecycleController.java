package com.furniflow.controller;
import com.furniflow.service.OrderLifecycleService;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/lifecycle")
public class OrderLifecycleController {
    private final OrderLifecycleService lifecycle;
    public OrderLifecycleController(OrderLifecycleService lifecycle){this.lifecycle=lifecycle;}
    @GetMapping("/orders/{id}") public OrderLifecycleService.Review preview(@PathVariable Long id){return lifecycle.preview(id);}
    @PostMapping("/orders/{id}/reconcile") public OrderLifecycleService.Review reconcile(@PathVariable Long id){return lifecycle.reconcile(id);}
}
