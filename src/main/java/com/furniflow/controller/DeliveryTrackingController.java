package com.furniflow.controller;
import com.furniflow.service.DeliveryTrackingService;
import org.springframework.http.ResponseEntity;
import org.springframework.http.CacheControl;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;
@RestController
@RequestMapping("/api/tracking")
public class DeliveryTrackingController {
    private final DeliveryTrackingService service;
    public DeliveryTrackingController(DeliveryTrackingService service){this.service=service;}
    @GetMapping("/active") public ResponseEntity<List<DeliveryTrackingService.Position>> active(){return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(service.active());}
    @PostMapping("/{id}/location") public ResponseEntity<Void> update(@PathVariable("id") Long id,@RequestBody DeliveryTrackingService.Fix fix,Authentication auth){service.update(id,auth.getName(),fix);return ResponseEntity.noContent().build();}
    @PostMapping("/{id}/stop") public ResponseEntity<Void> stop(@PathVariable("id") Long id,Authentication auth){service.stop(id,auth.getName());return ResponseEntity.noContent().build();}
}
