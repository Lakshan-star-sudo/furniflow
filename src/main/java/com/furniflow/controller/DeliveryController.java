
package com.furniflow.controller;

import com.furniflow.dto.DeliveryRequest;
import com.furniflow.dto.DeliveryResponse;
import com.furniflow.entity.Delivery;
import com.furniflow.service.DeliveryService;
import com.furniflow.repository.OrderProductRepository;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryService deliveryService;
    private final OrderProductRepository orderProductRepository;

    public DeliveryController(DeliveryService deliveryService, OrderProductRepository orderProductRepository) {
        this.deliveryService = deliveryService;
        this.orderProductRepository = orderProductRepository;
    }

    private Delivery toEntity(DeliveryRequest request) {
        Delivery delivery = new Delivery();
        delivery.setDeliveryDate(request.deliveryDate());
        delivery.setDeliveryAddress(request.deliveryAddress());
        delivery.setStatus(request.status());
        return delivery;
    }

    
private DeliveryResponse toResponse(Delivery delivery) {
    return new DeliveryResponse(
            delivery.getDeliveryId(),
            delivery.getOrder().getOrderId(),
            delivery.getDeliveryDate(),
            delivery.getDeliveryAddress(),
            delivery.getStatus(),
            delivery.getDriver() != null
                    ? delivery.getDriver().getUserId()
                    : null,
            delivery.getOrder().getCustomer().getName(),
            delivery.getOrder().getCustomer().getPhone(),
            orderProductRepository.findByOrderOrderId(delivery.getOrder().getOrderId())
                    .stream().map(line -> new DeliveryResponse.FurnitureLine(
                            line.getProduct().getProductName(), line.getQuantity())).toList(),
            delivery.getDeliveredAt(), delivery.getDeliveredBy(), delivery.getProofRecipient(), delivery.getProofNotes(), delivery.hasProofSignature()
    );
}

    

    @PostMapping
    public ResponseEntity<DeliveryResponse> create(
            @RequestParam Long orderId,
            @RequestBody DeliveryRequest request) {

        Delivery saved = deliveryService.createDelivery(
                orderId, toEntity(request));

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(toResponse(saved));
    }

    @GetMapping
    public ResponseEntity<List<DeliveryResponse>> getAll() {
        return ResponseEntity.ok(
                deliveryService.getAllDeliveries()
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<DeliveryResponse> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                toResponse(deliveryService.getDeliveryById(id))
        );
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<List<DeliveryResponse>> getByOrder(
            @PathVariable Long orderId) {

        return ResponseEntity.ok(
                deliveryService.getDeliveriesByOrder(orderId)
                        .stream()
                        .map(this::toResponse)
                        .toList()
        );
    }

    public record ScheduleRequest(java.time.LocalDate deliveryDate,String deliveryAddress){}
    @PutMapping("/{id}/schedule")
    public ResponseEntity<DeliveryResponse> reschedule(@PathVariable Long id,@RequestBody ScheduleRequest request){
        return ResponseEntity.ok(toResponse(deliveryService.updatePendingSchedule(id,request.deliveryDate(),request.deliveryAddress())));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DeliveryResponse> update(
            @PathVariable Long id,
            @RequestBody DeliveryRequest request) {

        return ResponseEntity.ok(
                toResponse(deliveryService.updateDelivery(
                        id, toEntity(request)))
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) {

        deliveryService.deleteDelivery(id);
        return ResponseEntity.noContent().build();
    }



@PutMapping("/{id}/assign-driver/{driverId}")
public ResponseEntity<DeliveryResponse> assignDriver(
        @PathVariable Long id,
        @PathVariable Long driverId) {

    Delivery delivery = deliveryService.assignDriver(id, driverId);

    return ResponseEntity.ok(toResponse(delivery));
}


@GetMapping("/my")
public ResponseEntity<List<DeliveryResponse>> getMyDeliveries(
        Authentication authentication) {

    return ResponseEntity.ok(
            deliveryService.getMyDeliveries(authentication.getName())
                    .stream()
                    .map(this::toResponse)
                    .toList()
    );
}


public record HandoverRequest(String recipient,String notes,String signaturePng){}
public record SignatureResponse(String signaturePng){}

// The existing GET delivery role rule restricts this to ADMIN and SALES_STAFF.
@GetMapping("/{id}/signature")
public ResponseEntity<SignatureResponse> signature(@PathVariable Long id) {
    Delivery delivery=deliveryService.getDeliveryById(id);
    if(!"DELIVERED".equals(delivery.getStatus())||!delivery.hasProofSignature())return ResponseEntity.notFound().build();
    return ResponseEntity.ok().cacheControl(org.springframework.http.CacheControl.noStore()).body(new SignatureResponse(delivery.getProofSignaturePng()));
}

@PutMapping("/{id}/my-status")
public ResponseEntity<DeliveryResponse> updateMyStatus(
        @PathVariable Long id,
        @RequestParam String status,
        @RequestBody(required=false) HandoverRequest handover,
        Authentication authentication) {

    Delivery delivery = handover==null
            ? deliveryService.updateMyDeliveryStatus(id, authentication.getName(), status)
            : handover.signaturePng()==null
                ? deliveryService.updateMyDeliveryStatus(id, authentication.getName(), status, handover.recipient(), handover.notes())
                : deliveryService.updateMyDeliveryStatus(id, authentication.getName(), status, handover.recipient(), handover.notes(), handover.signaturePng());

    return ResponseEntity.ok(toResponse(delivery));
}


}
