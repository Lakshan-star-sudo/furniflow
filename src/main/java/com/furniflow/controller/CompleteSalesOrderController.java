package com.furniflow.controller;

import com.furniflow.dto.CompleteSalesOrderRequest;
import com.furniflow.dto.CompleteSalesOrderResponse;
import com.furniflow.service.CompleteSalesOrderService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/sales-orders")
public class CompleteSalesOrderController {
    private final CompleteSalesOrderService service;
    public CompleteSalesOrderController(CompleteSalesOrderService service) {this.service = service;}
    @PostMapping("/complete")
    public ResponseEntity<CompleteSalesOrderResponse> create(@RequestBody CompleteSalesOrderRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }
}
