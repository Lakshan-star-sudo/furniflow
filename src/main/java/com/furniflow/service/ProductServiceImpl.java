package com.furniflow.service;

import com.furniflow.entity.Product;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.ProductRepository;
import org.springframework.stereotype.Service;
import com.furniflow.repository.ProductStockMovementRepository;
import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    @jakarta.persistence.PersistenceContext private jakarta.persistence.EntityManager em;
    private final ProductRepository productRepository;
    private final ProductStockMovementRepository stockMovementRepository;
    private final com.furniflow.repository.OrderProductRepository orderProducts;
   public ProductServiceImpl(
        ProductRepository productRepository,
        ProductStockMovementRepository stockMovementRepository, com.furniflow.repository.OrderProductRepository orderProducts) {

    this.productRepository = productRepository;
    this.stockMovementRepository = stockMovementRepository;
    this.orderProducts = orderProducts;
}

    
private void validateProduct(Product p) {
    if (p.getProductName() == null || p.getProductName().isBlank())
        throw new IllegalArgumentException("Product name is required");
    if (p.getStandardPrice() == null || p.getStandardPrice().signum() <= 0)
        throw new IllegalArgumentException("Selling price must be greater than zero");
    if ((p.getWidthCm()!=null && p.getWidthCm().signum()<=0)
        || (p.getDepthCm()!=null && p.getDepthCm().signum()<=0)
        || (p.getHeightCm()!=null && p.getHeightCm().signum()<=0))
        throw new IllegalArgumentException("Furniture dimensions must be positive when entered");
}

@Override
public Product createProduct(Product product) {
    if (product.getProductId() != null) throw new IllegalArgumentException("New products must not specify an existing ID");
    validateProduct(product);

    if (product.getStockQuantity() == null) {
        product.setStockQuantity(0);
    }

    if (product.getStockQuantity() < 0) {
        throw new IllegalArgumentException(
                "Product stock quantity cannot be negative");
    }

    return productRepository.save(product);
}


    @Override
    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    @Override
    public Product getProductById(Long id) {

        return productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public Product updateProduct(Long id, Product product) {
        validateProduct(product);

        Product existing = productRepository.findByIdForUpdate(id).orElseThrow(()->new ResourceNotFoundException("Product not found"));

        existing.setProductName(product.getProductName());
        existing.setCategory(product.getCategory());
        existing.setDescription(product.getDescription());
        existing.setStandardPrice(product.getStandardPrice());
        existing.setImage(product.getImage());
        if (product.getProductType() != existing.getProductType() && (stockMovementRepository.existsByProduct_ProductId(id) || orderProducts.existsByProduct_ProductId(id)))
            throw new IllegalArgumentException("Product type cannot change after it is used in an order or inventory movement");
        existing.setProductType(product.getProductType());
        existing.setWidthCm(product.getWidthCm());
        existing.setDepthCm(product.getDepthCm());
        existing.setHeightCm(product.getHeightCm());
        existing.setPrimaryMaterial(product.getPrimaryMaterial());
        existing.setFinish(product.getFinish());
        existing.setColour(product.getColour());
        existing.setWarranty(product.getWarranty());


        // Stock is deliberately NOT updated here.
        // Stock will later be controlled by inventory operations.

        return productRepository.save(existing);
    }

    
@Override
@org.springframework.transaction.annotation.Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
public void deleteProduct(Long id) {
    Product existing = productRepository.findByIdForUpdate(id)
        .orElseThrow(() -> new ResourceNotFoundException("Product not found"));
    if (existing.getStockQuantity() != null && existing.getStockQuantity() != 0)
        throw new IllegalArgumentException("Cannot delete a product with physical stock");
    if (stockMovementRepository.existsByProduct_ProductId(id) || orderProducts.existsByProduct_ProductId(id))
        throw new IllegalArgumentException("Cannot delete a product with order or stock movement history");
    // Quotation lines, routing and inventory events store scalar product IDs, not foreign keys.
    // Other checks also protect zero-quantity location and historical reservation records.
    for (String query : List.of(
            "select count(q) from Quotation q join q.lines l where l.productId = :id",
            "select count(r) from ProductionRouting r where r.productId = :id",
            "select count(e) from InventoryEvent e where e.productId = :id",
            "select count(b) from BomItem b where b.product.productId = :id",
            "select count(b) from LocationBalance b where b.product.productId = :id",
            "select count(r) from StockReservation r where r.product.productId = :id")) {
        if (em.createQuery(query, Long.class).setParameter("id", id).getSingleResult() > 0)
            throw new IllegalArgumentException("Cannot delete a product with quotation, manufacturing or inventory references");
    }
    try {
        productRepository.delete(existing);
        productRepository.flush();
    } catch (org.springframework.dao.DataIntegrityViolationException ex) {
        throw new IllegalArgumentException("Cannot delete this product because other records refer to it", ex);
    }
}

}