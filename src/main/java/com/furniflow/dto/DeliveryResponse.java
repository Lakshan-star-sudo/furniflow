package com.furniflow.dto;

import java.time.LocalDate;
import java.util.List;

/** Business context for admin and assigned-driver delivery screens. No staff passwords. */
public record DeliveryResponse(
        Long deliveryId,
        Long orderId,
        LocalDate deliveryDate,
        String deliveryAddress,
        String status,
        Long driverId,
        String customerName,
        String customerPhone,
        List<FurnitureLine> furniture,
        java.time.LocalDateTime deliveredAt,
        String deliveredBy,
        String proofRecipient,
        String proofNotes,
        boolean signatureCaptured
) {
    public record FurnitureLine(String productName, Integer quantity) {}
}
