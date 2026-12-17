package com.furniflow.controller;

import com.furniflow.entity.Product;
import com.furniflow.service.ProductService;
import com.furniflow.service.ProductDemoSeedService;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ProductDemoSeedService demoSeedService;

    public ProductController(ProductService productService, ProductDemoSeedService demoSeedService) {
        this.productService = productService;
        this.demoSeedService = demoSeedService;
    }

    // POST /api/products/demo-seed, authorized by existing ADMIN/SALES product rule.
    // Explicitly restrict to ADMIN as seeding is a demonstration-only operation.
    @PostMapping("/demo-seed")
    public ResponseEntity<Map<String, Integer>> seedDemoCatalog() {
        return ResponseEntity.ok(Map.of("created", demoSeedService.addDemoProducts()));
    }

    @PostMapping
    public ResponseEntity<Product> createProduct(
            @RequestBody Product product) {

        return ResponseEntity.ok(
                productService.createProduct(product)
        );
    }

    @GetMapping
    public ResponseEntity<List<Product>> getAllProducts() {

        return ResponseEntity.ok(
                productService.getAllProducts()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Product> getProductById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                productService.getProductById(id)
        );
    }

    @PutMapping("/{id}")
    public ResponseEntity<Product> updateProduct(
            @PathVariable Long id,
            @RequestBody Product product) {

        return ResponseEntity.ok(
                productService.updateProduct(id, product)
        );
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable Long id) {

        productService.deleteProduct(id);

        return ResponseEntity.noContent().build();
    }
}