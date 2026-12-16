package com.furniflow.controller;

import com.furniflow.service.FinishedGoodsReleaseService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/production/finished-goods")
public class FinishedGoodsReleaseController {
  private final com.furniflow.service.ProductionControlService service;
  private final com.furniflow.repository.FinishedGoodsReceiptRepository receipts;
  public FinishedGoodsReleaseController(com.furniflow.service.ProductionControlService service, com.furniflow.repository.FinishedGoodsReceiptRepository receipts){this.service=service;this.receipts=receipts;}
  @GetMapping("/received-items")
  public java.util.List<Long> receivedItems(){return receipts.findReceivedWorkItemIds();}
  @PostMapping("/receive/{workItemId}")
  public ResponseEntity<FinishedGoodsReleaseService.ReceiptResult> receive(@PathVariable Long workItemId){
    return ResponseEntity.status(HttpStatus.CREATED).body(service.receive(workItemId));
  }
}
