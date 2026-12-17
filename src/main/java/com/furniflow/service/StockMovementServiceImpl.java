
package com.furniflow.service;

import com.furniflow.entity.Material;
import com.furniflow.entity.StockMovement;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.MaterialRepository;
import com.furniflow.repository.StockMovementRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import com.furniflow.entity.WorkOrderItem;
import com.furniflow.repository.WorkOrderItemRepository;

@Service
public class StockMovementServiceImpl
        implements StockMovementService {

    private final StockMovementRepository stockMovementRepository;
    private final MaterialRepository materialRepository;
    private final WorkOrderItemRepository workOrderItemRepository;
    private static final Set<String> VALID_TYPES =
            Set.of("STOCK_IN", "STOCK_OUT", "ADJUSTMENT");

    public StockMovementServiceImpl(
        StockMovementRepository stockMovementRepository,
        MaterialRepository materialRepository,
        WorkOrderItemRepository workOrderItemRepository) {

    this.stockMovementRepository = stockMovementRepository;
    this.materialRepository = materialRepository;
    this.workOrderItemRepository = workOrderItemRepository;
}

    @Override
    @Transactional
    public StockMovement createStockMovement(
            Long materialId,
            StockMovement stockMovement) {

        Material material = materialRepository
                .findByIdForUpdate(materialId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Material not found with ID: "
                                        + materialId));

        String type = stockMovement.getMovementType();
        BigDecimal quantity = stockMovement.getQuantity();

        if (type == null || !VALID_TYPES.contains(type)) {
            throw new IllegalArgumentException(
                    "Invalid stock movement type");
        }

        if (quantity == null) {
            throw new IllegalArgumentException(
                    "Stock movement quantity is required");
        }

        if (quantity.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Stock movement quantity cannot be negative");
        }

        if (!"ADJUSTMENT".equals(type)
                && quantity.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException(
                    "Stock movement quantity must be greater than zero");
        }
// Legacy ad-hoc work-order stock issues bypass BOM and duplicate protections.
        if (stockMovement.getWorkOrderItem() != null) {
            throw new IllegalArgumentException("Use Work Order Material Issue to consume production materials");
        }
        WorkOrderItem workOrderItem = null;
        BigDecimal currentStock = material.getQuantityInStock();
        BigDecimal newStock;

        switch (type) {

            case "STOCK_IN":
                newStock = currentStock.add(quantity);
                break;

            case "STOCK_OUT":
                newStock = currentStock.subtract(quantity);
                break;

            case "ADJUSTMENT":
                newStock = quantity;
                break;

            default:
                throw new IllegalArgumentException(
                        "Invalid stock movement type");
        }

        if (newStock.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException(
                    "Insufficient material stock");
        }

        material.setQuantityInStock(newStock);
        materialRepository.save(material);

        StockMovement movement = new StockMovement();

    
movement.setMaterial(material);
movement.setMovementType(type);
movement.setQuantity(quantity);
movement.setMovementDate(LocalDateTime.now());
movement.setRemarks(stockMovement.getRemarks());
movement.setWorkOrderItem(workOrderItem);

return stockMovementRepository.save(movement);

    }

    @Override
    @Transactional(readOnly = true)
    public List<StockMovement> getAllStockMovements() {

        return stockMovementRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public StockMovement getStockMovementById(
            Long movementId) {

        return stockMovementRepository.findById(movementId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Stock movement not found with ID: "
                                        + movementId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<StockMovement> getStockMovementsByMaterial(
            Long materialId) {

        if (!materialRepository.existsById(materialId)) {
            throw new ResourceNotFoundException(
                    "Material not found with ID: " + materialId);
        }

        return stockMovementRepository
                .findByMaterial_MaterialIdOrderByMovementDateDesc(
                        materialId);
    }
}
