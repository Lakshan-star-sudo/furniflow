package com.furniflow.controller;
import com.furniflow.service.OrderTimelineService;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/order-timeline")
public class OrderTimelineController {
    private final OrderTimelineService service;
    public OrderTimelineController(OrderTimelineService service){this.service=service;}
    @GetMapping("/{id}") public OrderTimelineService.Timeline get(@PathVariable Long id){return service.get(id);}
}
