package com.furniflow.controller;

import com.furniflow.service.ManufacturingPlanService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/production/plans")
public class ManufacturingPlanController {
  private final ManufacturingPlanService service;
  public ManufacturingPlanController(ManufacturingPlanService service){this.service=service;}
  @PostMapping("/from-order/{orderId}")
  public ResponseEntity<ManufacturingPlanService.PlanResult> plan(@PathVariable Long orderId){
    return ResponseEntity.status(HttpStatus.CREATED).body(service.plan(orderId));
  }
}
