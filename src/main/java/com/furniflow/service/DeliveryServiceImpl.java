
package com.furniflow.service;

import com.furniflow.entity.Delivery;
import com.furniflow.entity.Order;
import com.furniflow.entity.OrderProduct;
import com.furniflow.entity.ProductStockMovement;
import com.furniflow.repository.OrderProductRepository;
import java.util.Map;
import java.util.TreeMap;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.DeliveryRepository;
import com.furniflow.repository.OrderRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import com.furniflow.entity.User;
import com.furniflow.entity.Role;
import com.furniflow.repository.UserRepository;



@Service
public class DeliveryServiceImpl implements DeliveryService {

    private final DeliveryRepository deliveryRepository;
    private final OrderRepository orderRepository;
    private final UserRepository userRepository;
    private final OrderProductRepository orderProductRepository;
    private final ProductStockMovementService stockMovementService;
    private final OrderLifecycleService lifecycle;
    private final LocationInventoryService inventory;
    private static final Set<String> VALID_STATUSES =
            Set.of("PENDING", "IN_TRANSIT", "DELIVERED", "CANCELLED");

    
public DeliveryServiceImpl(
        DeliveryRepository deliveryRepository,
        OrderRepository orderRepository,
        UserRepository userRepository,
        OrderProductRepository orderProductRepository,
        ProductStockMovementService stockMovementService, OrderLifecycleService lifecycle, LocationInventoryService inventory) {

    this.deliveryRepository = deliveryRepository;
    this.orderRepository = orderRepository;
    this.userRepository = userRepository;
    this.orderProductRepository = orderProductRepository;
    this.stockMovementService = stockMovementService;
    this.lifecycle = lifecycle;
    this.inventory = inventory;
}


    private Delivery findDelivery(Long deliveryId) {
        return deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Delivery not found with ID: " + deliveryId));
    }

    private Delivery findDeliveryForUpdate(Long deliveryId) {
        return deliveryRepository.findByIdForUpdate(deliveryId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Delivery not found with ID: " + deliveryId));
    }

    /**
     * Issues the entire customer order on dispatch, once per delivery.
     * Product stock is locked and updated by ProductStockMovementService in the
     * same transaction; any insufficient-stock failure rolls everything back.
     */
    private void issueStockIfRequired(Delivery delivery, Order order) {
        if ("CUSTOMER_PICKUP".equals(order.getFulfillmentMethod()))throw new IllegalArgumentException("Customer pickup orders cannot be dispatched as deliveries");
        if (delivery.isStockIssued()) return;

        List<OrderProduct> lines = orderProductRepository.findByOrderOrderId(
                delivery.getOrder().getOrderId());
        if (lines.isEmpty()) {
            throw new IllegalArgumentException("Cannot dispatch an order with no furniture items");
        }
        lifecycle.requireDispatch(order,delivery,lines);
        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderProduct line : lines) {
            if (line.getProduct() == null || line.getProduct().getProductId() == null
                    || line.getQuantity() == null || line.getQuantity() <= 0) {
                throw new IllegalArgumentException("Order contains an invalid furniture line");
            }
            quantities.merge(line.getProduct().getProductId(), line.getQuantity(), Math::addExact);
        }
        inventory.consume(order, quantities, "Delivery DLV-"+delivery.getDeliveryId()+" dispatch for SO-"+order.getOrderId());
        delivery.setStockIssued(true);
    }

    private String currentActor(){var a=org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();return a==null?null:a.getName();}

    private void validateAddress(String address) {
        if (address == null || address.isBlank()) {
            throw new IllegalArgumentException(
                    "Delivery address is required");
        }
    }

    private void validateDate(LocalDate date) {
        if (date == null) {
            throw new IllegalArgumentException(
                    "Delivery date is required");
        }

        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "Delivery date cannot be in the past");
        }
    }

    private void validateStatus(String status) {
        if (!VALID_STATUSES.contains(status)) {
            throw new IllegalArgumentException(
                    "Invalid delivery status");
        }
    }

    private void validateTransition(
            String currentStatus, String newStatus) {

        if (currentStatus.equals(newStatus)) {
            return;
        }

        boolean allowed = switch (currentStatus) {
            case "PENDING" ->
                    newStatus.equals("IN_TRANSIT")
                    || newStatus.equals("CANCELLED");

            case "IN_TRANSIT" ->
                    newStatus.equals("DELIVERED")
                    || newStatus.equals("CANCELLED");

            default -> false;
        };

        if (!allowed) {
            throw new IllegalArgumentException(
                    "Invalid delivery status transition");
        }
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Delivery createDelivery(
            Long orderId, Delivery delivery) {

        Order order = lifecycle.lock(orderId);
        if("CUSTOMER_PICKUP".equals(order.getFulfillmentMethod()))throw new IllegalArgumentException("Customer pickup orders do not require delivery");
        if(!OrderLifecycleService.confirmed(order)||"IN_TRANSIT".equals(order.getStatus())) throw new IllegalArgumentException("Confirm the sales order before scheduling delivery");

        validateDate(delivery.getDeliveryDate());
        validateAddress(delivery.getDeliveryAddress());

        if (deliveryRepository.existsByOrder_OrderId(orderId)) {
            throw new IllegalArgumentException("A delivery already exists for this sales order");
        }

        Delivery newDelivery = new Delivery();
        newDelivery.setOrder(order);
        newDelivery.setDeliveryDate(delivery.getDeliveryDate());
        newDelivery.setDeliveryAddress(
                delivery.getDeliveryAddress().trim());
        newDelivery.setStatus("PENDING");

        newDelivery.recordSchedule(currentActor());
        return deliveryRepository.save(newDelivery);
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Delivery updatePendingSchedule(Long id, LocalDate date, String address){
        Delivery existing=findDeliveryForUpdate(id);
        if(!"PENDING".equals(existing.getStatus())||existing.isStockIssued())throw new IllegalArgumentException("Only pending, undispatched deliveries can be rescheduled");
        validateDate(date);validateAddress(address);
        existing.setDeliveryDate(date);existing.setDeliveryAddress(address.trim());
        return deliveryRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Delivery> getAllDeliveries() {
        return deliveryRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Delivery getDeliveryById(Long deliveryId) {
        return findDelivery(deliveryId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Delivery> getDeliveriesByOrder(Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException(
                    "Order not found with ID: " + orderId);
        }

        return deliveryRepository.findByOrder_OrderId(orderId);
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Delivery updateDelivery(
            Long deliveryId, Delivery updatedDelivery) {

        Delivery existing = findDeliveryForUpdate(deliveryId);

        if ("DELIVERED".equals(existing.getStatus())
                || "CANCELLED".equals(existing.getStatus())) {
            throw new IllegalArgumentException(
                    "Completed or cancelled deliveries cannot be updated");
        }

        if (updatedDelivery.getDeliveryDate() != null) {
            validateDate(updatedDelivery.getDeliveryDate());
            existing.setDeliveryDate(
                    updatedDelivery.getDeliveryDate());
        }

        if (updatedDelivery.getDeliveryAddress() != null) {
            validateAddress(updatedDelivery.getDeliveryAddress());
            existing.setDeliveryAddress(
                    updatedDelivery.getDeliveryAddress().trim());
        }

        if (updatedDelivery.getStatus() != null) {
            validateStatus(updatedDelivery.getStatus());
            validateTransition(
                    existing.getStatus(),
                    updatedDelivery.getStatus());

            if ("IN_TRANSIT".equals(updatedDelivery.getStatus())
                    || "DELIVERED".equals(updatedDelivery.getStatus())) {
                if (existing.getDriver() == null) {
                    throw new IllegalArgumentException("Assign a delivery driver before dispatch");
                }
                Order order=lifecycle.lock(existing.getOrder().getOrderId());
                if(("DELIVERED".equals(updatedDelivery.getStatus())||"IN_TRANSIT".equals(existing.getStatus()))&&!existing.isStockIssued()) throw new IllegalArgumentException("Missing dispatch evidence; review this legacy delivery");
                issueStockIfRequired(existing,order);
                existing.recordTransition(updatedDelivery.getStatus(),currentActor());
                existing.setStatus(updatedDelivery.getStatus());
                lifecycle.afterDelivery(order,existing);
            }
            if ("CANCELLED".equals(updatedDelivery.getStatus()) && existing.isStockIssued()) {
                throw new IllegalArgumentException("Dispatched furniture must be returned to stock before cancellation");
            }
            existing.setStatus(updatedDelivery.getStatus());
        }

        return deliveryRepository.save(existing);
    }

    @Override
    @Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteDelivery(Long deliveryId) {

        Delivery delivery = findDeliveryForUpdate(deliveryId);

        if (!"PENDING".equals(delivery.getStatus())) {
            throw new IllegalArgumentException(
                    "Only pending deliveries can be deleted");
        }

        deliveryRepository.delete(delivery);
    }



@Override
@Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public Delivery assignDriver(Long deliveryId, Long driverId) {

    Delivery delivery = findDeliveryForUpdate(deliveryId);

    if (!"PENDING".equals(delivery.getStatus())) {
        throw new IllegalArgumentException(
                "Only pending deliveries can be assigned a driver");
    }

    User driver = userRepository.findById(driverId)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "User not found with ID: " + driverId));

    if (driver.getRole() != Role.DELIVERY_DRIVER) {
        throw new IllegalArgumentException(
                "Selected user is not a delivery driver");
    }

    if (!"ACTIVE".equals(driver.getStatus())) {
        throw new IllegalArgumentException(
                "Delivery driver must be active");
    }

    delivery.setDriver(driver);

    return deliveryRepository.save(delivery);
}


@Override
@Transactional(readOnly = true)
public List<Delivery> getMyDeliveries(String email) {

    User driver = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "Driver account not found"));

    if (driver.getRole() != Role.DELIVERY_DRIVER) {
        throw new IllegalArgumentException(
                "Only delivery drivers can access assigned deliveries");
    }

    if (!"ACTIVE".equals(driver.getStatus())) {
        throw new IllegalArgumentException(
                "Driver account is not active");
    }

    return deliveryRepository.findByDriver_UserId(
            driver.getUserId()
    );
}


@Override
@Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public Delivery updateMyDeliveryStatus(
        Long deliveryId,
        String email,
        String newStatus) {
    return updateMyDeliveryStatus(deliveryId,email,newStatus,null,null);
}

@Override
@Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public Delivery updateMyDeliveryStatus(Long deliveryId,String email,String newStatus,String recipient,String notes) {
    return updateMyDeliveryStatus(deliveryId,email,newStatus,recipient,notes,null);
}

@Override
@Transactional(isolation = org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public Delivery updateMyDeliveryStatus(Long deliveryId,String email,String newStatus,String recipient,String notes,String signaturePng) {
    Delivery delivery = findDeliveryForUpdate(deliveryId);

    User driver = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException(
                    "Driver account not found"));

    if (driver.getRole() != Role.DELIVERY_DRIVER || !"ACTIVE".equals(driver.getStatus())) {
        throw new IllegalArgumentException(
                "Only active delivery drivers can update delivery status");
    }

    if (delivery.getDriver() == null
            || !delivery.getDriver().getUserId()
                    .equals(driver.getUserId())) {
        throw new org.springframework.security.access.AccessDeniedException(
                "This delivery is not assigned to you");
    }

    if (newStatus == null
            || !Set.of("IN_TRANSIT", "DELIVERED").contains(newStatus)) {
        throw new IllegalArgumentException(
                "Drivers can only set IN_TRANSIT or DELIVERED");
    }

    validateTransition(delivery.getStatus(), newStatus);
    recipient=recipient==null||recipient.isBlank()?null:recipient.trim();
    notes=notes==null||notes.isBlank()?null:notes.trim();
    if((recipient!=null&&recipient.length()>120)||(notes!=null&&notes.length()>500))throw new IllegalArgumentException("Recipient or delivery notes exceed their allowed length");
    if(!"DELIVERED".equals(newStatus)&&(recipient!=null||notes!=null||(signaturePng!=null&&!signaturePng.isBlank())))throw new IllegalArgumentException("Handover details can only be recorded at delivery completion");
    boolean firstCompletion="DELIVERED".equals(newStatus)&&!"DELIVERED".equals(delivery.getStatus());
    String validatedSignature=firstCompletion?DeliverySignature.normalize(signaturePng):null;

    Order order=lifecycle.lock(delivery.getOrder().getOrderId());
    if(("DELIVERED".equals(newStatus)||"IN_TRANSIT".equals(delivery.getStatus()))&&!delivery.isStockIssued())throw new IllegalArgumentException("Missing dispatch evidence; review this legacy delivery");
    issueStockIfRequired(delivery,order);
    delivery.recordTransition(newStatus,email);
    if(firstCompletion)delivery.recordProof(recipient,notes,validatedSignature);
    delivery.setStatus(newStatus);
    lifecycle.afterDelivery(order,delivery);

    return deliveryRepository.save(delivery);
}


}
