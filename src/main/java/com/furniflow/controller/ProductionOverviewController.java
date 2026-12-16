package com.furniflow.controller;

import com.furniflow.dto.ProductionOverviewResponse;
import com.furniflow.service.ProductionOverviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/production")
public class ProductionOverviewController {
    private final ProductionOverviewService service;
    public ProductionOverviewController(ProductionOverviewService service) { this.service=service; }
    @GetMapping("/overview")
    public ProductionOverviewResponse overview() { return service.overview(); }
}
