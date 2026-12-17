
package com.furniflow.service;

import com.furniflow.entity.Product;
import com.furniflow.entity.ProductStockMovement;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.ProductRepository;
import com.furniflow.repository.ProductStockMovementRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ProductStockMovementServiceImpl
        implements ProductStockMovementService {

    private final ProductStockMovementRepository movementRepository;
    private final ProductRepository productRepository;
    private final com.furniflow.repository.LocationBalanceRepository balances;
    private final com.furniflow.repository.StockReservationRepository reservations;
    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;

    private static final Set<String> VALID_TYPES =
            Set.of("STOCK_IN", "STOCK_OUT", "ADJUSTMENT");

    public ProductStockMovementServiceImpl(
            ProductStockMovementRepository movementRepository,
            ProductRepository productRepository, com.furniflow.repository.LocationBalanceRepository balances, com.furniflow.repository.StockReservationRepository reservations) {
        this.balances=balances;this.reservations=reservations;

        this.movementRepository = movementRepository;
        this.productRepository = productRepository;
    }

    @Override
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public ProductStockMovement createStockMovement(
            Long productId,
            ProductStockMovement stockMovement) {

        Product product = productRepository
                .findByIdForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with ID: " + productId));

        if(em!=null){em.flush();em.refresh(product,jakarta.persistence.LockModeType.PESSIMISTIC_WRITE);}
        String type = stockMovement.getMovementType();
        Integer quantity = stockMovement.getQuantity();

        if (type == null || !VALID_TYPES.contains(type)) {
            throw new IllegalArgumentException(
                    "Invalid product stock movement type");
        }

        if (quantity == null) {
            throw new IllegalArgumentException(
                    "Stock movement quantity is required");
        }

        if (quantity < 0) {
            throw new IllegalArgumentException(
                    "Stock movement quantity cannot be negative");
        }

        if (!"ADJUSTMENT".equals(type) && quantity == 0) {
            throw new IllegalArgumentException(
                    "Stock movement quantity must be greater than zero");
        }

        int currentStock = product.getStockQuantity() == null
                ? 0
                : product.getStockQuantity();

        long newStock;

        switch (type) {
            case "STOCK_IN":
                newStock = (long) currentStock + quantity;
                break;

            case "STOCK_OUT":
                newStock = (long) currentStock - quantity;
                break;

            case "ADJUSTMENT":
                newStock = quantity;
                break;

            default:
                throw new IllegalArgumentException(
                        "Invalid product stock movement type");
        }

        if (newStock < 0) {
            throw new IllegalArgumentException(
                    "Insufficient finished product stock");
        }

        if (newStock > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(
                    "Finished product stock exceeds the allowed limit");
        }

        if (!"STOCK_IN".equals(type)) {
            long allocated = balances.findByProduct_ProductId(productId).stream().mapToLong(b->b.quantity).sum();
            long unallocatedReserved = reservations.findByProduct_ProductIdAndStatus(productId,"ACTIVE").stream().filter(r->"UNALLOCATED".equals(r.locationKey)).mapToLong(r->r.quantity).sum();
            if(newStock < allocated + unallocatedReserved) throw new IllegalArgumentException("Cannot consume or adjust allocated or reserved stock; use location inventory and order fulfillment");
        }
        product.setStockQuantity((int) newStock);
        productRepository.save(product);

        ProductStockMovement movement = new ProductStockMovement();
        movement.setProduct(product);
        movement.setMovementType(type);
        movement.setQuantity(quantity);
        movement.setMovementDate(LocalDateTime.now());
        movement.setRemarks(stockMovement.getRemarks());

        return movementRepository.save(movement);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductStockMovement> getAllStockMovements() {
        return movementRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductStockMovement getStockMovementById(Long movementId) {
        return movementRepository.findById(movementId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product stock movement not found with ID: "
                                        + movementId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductStockMovement> getStockMovementsByProduct(
            Long productId) {

        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException(
                    "Product not found with ID: " + productId);
        }

        return movementRepository
                .findByProduct_ProductIdOrderByMovementDateDesc(productId);
    }
}
