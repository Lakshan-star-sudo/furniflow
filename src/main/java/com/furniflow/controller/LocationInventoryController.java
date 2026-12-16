package com.furniflow.controller;
import com.furniflow.service.LocationInventoryService;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController @RequestMapping("/api/location-inventory")
public class LocationInventoryController {
 private final LocationInventoryService service;
 public LocationInventoryController(LocationInventoryService service){this.service=service;}
 public record Transfer(Long productId,String from,String to,int quantity,String notes){}
 @GetMapping public LocationInventoryService.Snapshot snapshot(){return service.snapshot();}
 @GetMapping("/history") public List<com.furniflow.entity.InventoryEvent> history(){return service.history();}
 @PostMapping("/transfer") public void transfer(@RequestBody Transfer t){service.transfer(t.productId(),t.from(),t.to(),t.quantity(),t.notes());}
 @PostMapping("/reserve/{id}") public void reserve(@PathVariable Long id){service.reserve(id);}
 @PostMapping("/cancel/{id}") public void cancel(@PathVariable Long id){service.cancel(id);}
}
