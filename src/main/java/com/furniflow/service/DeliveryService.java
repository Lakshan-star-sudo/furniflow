
package com.furniflow.service;

import com.furniflow.entity.Delivery;
import java.util.List;

public interface DeliveryService {

    Delivery createDelivery(Long orderId, Delivery delivery);
    Delivery assignDriver(Long deliveryId, Long driverId);
    List<Delivery> getAllDeliveries();
    List<Delivery> getMyDeliveries(String email);

    Delivery getDeliveryById(Long deliveryId);

    List<Delivery> getDeliveriesByOrder(Long orderId);

    Delivery updateDelivery(Long deliveryId, Delivery delivery);

    Delivery updatePendingSchedule(Long deliveryId, java.time.LocalDate date, String address);

    void deleteDelivery(Long deliveryId);

Delivery updateMyDeliveryStatus(Long deliveryId,String email,String newStatus,String recipient,String notes);
Delivery updateMyDeliveryStatus(Long deliveryId,String email,String newStatus,String recipient,String notes,String signaturePng);

Delivery updateMyDeliveryStatus(
        Long deliveryId,
        String email,
        String newStatus
);

}
