package com.furniflow.service;

import com.furniflow.entity.Product;
import com.furniflow.entity.ProductStockMovement;
import com.furniflow.entity.ProductType;
import com.furniflow.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Service
public class ProductDemoSeedService {
    private final ProductRepository products;
    private final ProductStockMovementService movements;
    public ProductDemoSeedService(ProductRepository products, ProductStockMovementService movements) {
        this.products = products;
        this.movements = movements;
    }
    private record DemoItem(String name, String category, ProductType type,
                            String description, String image, String price, int openingStock) {}
    private static final List<DemoItem> DEMO = List.of(
        new DemoItem("Solid Oak Dining Table", "Dining Tables", ProductType.MANUFACTURED, "Six-seat solid oak table with natural oil finish.", "oak-dining-table.jpg", "78500", 4),
        new DemoItem("Mahogany Dining Chair", "Dining Chairs", ProductType.MANUFACTURED, "Upholstered hardwood dining chair.", "mahogany-chair.jpg", "18500", 12),
        new DemoItem("King Size Wooden Bed", "Beds", ProductType.MANUFACTURED, "Premium timber bed frame, king size.", "king-bed.jpg", "135000", 3),
        new DemoItem("Three-Door Wardrobe", "Wardrobes", ProductType.MANUFACTURED, "Three-door wardrobe with shelving and hanging rails.", "wardrobe.jpg", "112000", 2),
        new DemoItem("Modern TV Console", "TV Units", ProductType.MANUFACTURED, "Low-profile living-room TV console.", "tv-console.jpg", "48500", 6),
        new DemoItem("Compact Office Desk", "Office Furniture", ProductType.MANUFACTURED, "Minimal home-office desk with storage.", "office-desk.jpg", "39500", 5),
        new DemoItem("Bookshelf Display Unit", "Storage", ProductType.MANUFACTURED, "Open shelving in engineered wood.", "bookshelf.jpg", "32000", 6),
        new DemoItem("Wooden Coffee Table", "Coffee Tables", ProductType.MANUFACTURED, "Classic coffee table with lower shelf.", "coffee-table.jpg", "29500", 8),
        new DemoItem("Stackable Plastic Chair", "Plastic Furniture", ProductType.RESALE, "Easy-clean stackable molded plastic chair.", "plastic-chair.jpg", "2850", 35),
        new DemoItem("Round Plastic Patio Table", "Outdoor Furniture", ProductType.RESALE, "Weather-resistant four-seat patio table.", "plastic-table.jpg", "8900", 14),
        new DemoItem("Plastic Utility Stool", "Plastic Furniture", ProductType.RESALE, "Lightweight multi-purpose utility stool.", "plastic-stool.jpg", "1250", 50),
        new DemoItem("Folding Banquet Chair", "Chairs", ProductType.RESALE, "Metal-frame foldable event chair.", "folding-chair.jpg", "4750", 28),
        new DemoItem("Garden Lounge Chair", "Outdoor Furniture", ProductType.RESALE, "Low-maintenance outdoor reclining lounge chair.", "lounge-chair.svg", "16500", 10),
        new DemoItem("Executive Office Chair", "Office Furniture", ProductType.RESALE, "Adjustable swivel chair with padded seating.", "office-chair.svg", "32500", 9),
        new DemoItem("Full Length Mirror", "Home Accessories", ProductType.RESALE, "Tall full-length mirror with protective frame.", "mirror.svg", "11800", 12),
        new DemoItem("Plastic Storage Cabinet", "Storage", ProductType.RESALE, "Water-resistant modular storage cabinet.", "storage-cabinet.svg", "17900", 7),
        new DemoItem("Six-Seater Mahogany Dining Set", "Dining Tables", ProductType.MANUFACTURED, "Dining set with six upholstered chairs; natural walnut stain.", "oak-dining-table.jpg", "189000", 3),
        new DemoItem("Classic Solid Wood Dining Chair", "Dining Chairs", ProductType.MANUFACTURED, "Kiln-dried mahogany side chair with upholstered cushion.", "mahogany-chair.jpg", "24500", 16),
        new DemoItem("Queen Platform Bed", "Beds", ProductType.MANUFACTURED, "Queen-size wooden bed frame with headboard.", "king-bed.jpg", "99500", 4),
        new DemoItem("Sliding Door Wardrobe", "Wardrobes", ProductType.MANUFACTURED, "Full-height wardrobe with ample hanging and shelf space.", "wardrobe.jpg", "148000", 2),
        new DemoItem("Two Drawer Study Desk", "Office Furniture", ProductType.MANUFACTURED, "Compact writing desk with practical storage drawers.", "office-desk.jpg", "44500", 7),
        new DemoItem("Lowline Media Cabinet", "TV Units", ProductType.MANUFACTURED, "Modern hardwood media unit with cable openings.", "tv-console.jpg", "59500", 5),
        new DemoItem("Tall Open Bookcase", "Storage", ProductType.MANUFACTURED, "Five-level bookshelf with timber-grain shelves.", "bookshelf.jpg", "38500", 6),
        new DemoItem("Oval Coffee Table", "Coffee Tables", ProductType.MANUFACTURED, "Rounded timber coffee table with a lower display shelf.", "coffee-table.jpg", "36500", 8),
        new DemoItem("White Patio Armchair", "Plastic Furniture", ProductType.RESALE, "Stackable white polypropylene patio armchair.", "plastic-chair.jpg", "3450", 42),
        new DemoItem("Weatherproof Garden Table", "Outdoor Furniture", ProductType.RESALE, "Round weather-resistant four-seat outdoor table.", "plastic-table.jpg", "10900", 18),
        new DemoItem("Rattan-Style Utility Stool", "Plastic Furniture", ProductType.RESALE, "Lightweight brown resin-finish utility stool.", "plastic-stool.jpg", "1950", 34),
        new DemoItem("Black Folding Event Chair", "Chairs", ProductType.RESALE, "Metal-frame folding chair with padded black seat.", "folding-chair.jpg", "5900", 24)
    );

    // Idempotent seed routine used by the explicitly enabled demonstration profile.
    @Transactional
    public int addDemoProducts() {
        int added = 0;
        List<Product> existing = products.findAll();
        for (DemoItem item : DEMO) {
            Product match = existing.stream().filter(p ->
                item.name().equalsIgnoreCase(p.getProductName()) && item.category().equalsIgnoreCase(p.getCategory()))
                .findFirst().orElse(null);
            if (match != null) {
                // Upgrade only the bundled seed illustration; do not overwrite merchant-selected images.
                if (match.getImage() != null && match.getImage().startsWith("/catalog/") &&
                    match.getImage().endsWith(".svg") && item.image().endsWith(".jpg")) {
                    match.setImage("/catalog/" + item.image());
                    products.save(match);
                }
                continue;
            }
            Product p = new Product();
            p.setProductName(item.name());
            p.setCategory(item.category());
            p.setProductType(item.type());
            p.setDescription(item.description());
            p.setImage("/catalog/" + item.image());
            p.setStandardPrice(new BigDecimal(item.price()));
            p.setStockQuantity(0);
            p = products.save(p);
            if (item.openingStock() > 0) {
                ProductStockMovement m = new ProductStockMovement();
                m.setMovementType("STOCK_IN");
                m.setQuantity(item.openingStock());
                m.setRemarks("DEMO opening inventory balance; not a live manufacturing receipt or purchase order");
                movements.createStockMovement(p.getProductId(), m);
            }
            added++;
        }
        return added;
    }
}
