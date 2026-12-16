package com.furniflow.service;

import com.furniflow.entity.*;
import com.furniflow.repository.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Idempotent sample business dataset for evaluation. Enabled only by
 * furniflow.demo.enabled=true. Never substitutes for real transactions.
 * Existing records are preserved; the seeded names are marked DEMO.
 */
@Component
@ConditionalOnProperty(name = "furniflow.demo.enabled", havingValue = "true")
public class FurniFlowDemoData implements ApplicationRunner {
    private final ProductDemoSeedService productSeed;
    private final ProductRepository products;
    private final CustomerRepository customers;
    private final SupplierRepository suppliers;
    private final ShowroomRepository showrooms;
    private final QuotationRepository quotations;
    private final OrderRepository orders;
    private final OrderProductRepository orderProducts;
    private final WorkOrderRepository workOrders;
    private final WorkOrderItemRepository workItems;
    private final JobRepository jobs;
    private final ProductionStageRepository stages;
    private final QualityCheckRepository qualityChecks;
    private final InvoiceRepository invoices;
    private final PaymentRepository payments;
    private final DeliveryRepository deliveries;
    private final WarehouseRepository warehouses;
    private final MaterialRepository materials;
    private final SupplierMaterialRepository supplierMaterials;
    private final StockMovementService materialMovements;
    private final StockMovementRepository movementRecords;

    public FurniFlowDemoData(ProductDemoSeedService productSeed,
        ProductRepository products, CustomerRepository customers,
        SupplierRepository suppliers, ShowroomRepository showrooms,
        QuotationRepository quotations, OrderRepository orders,
        OrderProductRepository orderProducts, WorkOrderRepository workOrders,
        WorkOrderItemRepository workItems, JobRepository jobs,
        ProductionStageRepository stages, QualityCheckRepository qualityChecks,
        InvoiceRepository invoices, PaymentRepository payments,
        DeliveryRepository deliveries, WarehouseRepository warehouses,
        MaterialRepository materials, SupplierMaterialRepository supplierMaterials,
        StockMovementService materialMovements, StockMovementRepository movementRecords) {
        this.productSeed = productSeed;
        this.products = products;
        this.customers = customers;
        this.suppliers = suppliers;
        this.showrooms = showrooms;
        this.quotations = quotations;
        this.orders = orders;
        this.orderProducts = orderProducts;
        this.workOrders = workOrders;
        this.workItems = workItems;
        this.jobs = jobs;
        this.stages = stages;
        this.qualityChecks = qualityChecks;
        this.invoices = invoices;
        this.payments = payments;
        this.deliveries = deliveries;
        this.warehouses=warehouses; this.materials=materials;
        this.supplierMaterials=supplierMaterials;
        this.materialMovements=materialMovements;
        this.movementRecords=movementRecords;
    }

    private static BigDecimal cash(String amount) { return new BigDecimal(amount); }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        productSeed.addDemoProducts();
        LocalDate now = LocalDate.now();
        Showroom showroom = showrooms.findAll().stream().findFirst().orElseGet(() -> {
            Showroom s = new Showroom();
            s.setShowroomName("DEMO | Main Furniture Showroom");
            s.setLocation("Colombo");
            s.setPhone("0112340000");
            s.setStatus("ACTIVE");
            return showrooms.save(s);
        });

        supplier("DEMO | Ceylon Hardwood Traders", "S. Fernando", "0772010101", "hardwood-demo@example.com", "Moratuwa");
        supplier("DEMO | Island Plastics Wholesale", "D. Silva", "0772010102", "plastics-demo@example.com", "Wattala");
        supplier("DEMO | Upholstery & Fabric House", "A. Perera", "0772010103", "fabric-demo@example.com", "Kelaniya");
        supplier("DEMO | Cabinet Hardware Distributors", "M. Niyas", "0772010104", "hardware-demo@example.com", "Colombo 11");
        supplier("DEMO | Outdoor Living Imports", "K. Jayasinghe", "0772010105", "outdoor-demo@example.com", "Negombo");

        Warehouse mainWarehouse = warehouses.findAll().stream().findFirst().orElseGet(() -> {
            Warehouse x = new Warehouse(); x.setWarehouseName("DEMO | Raw Material Warehouse");
            x.setLocation("Moratuwa"); x.setStatus("ACTIVE"); return warehouses.save(x);
        });
        Material oak = material(mainWarehouse, "DEMO | Kiln-dried Oak Timber", "Timber", "m3", "12", "2", "85000");
        Material ply = material(mainWarehouse, "DEMO | Furniture-grade Plywood", "Timber Panels", "sheet", "65", "12", "4800");
        material(mainWarehouse, "DEMO | Carpenter's Adhesive", "Adhesives", "L", "35", "8", "1600");
        Material lacquer = material(mainWarehouse, "DEMO | Satin Polyurethane Lacquer", "Finishing", "L", "9", "10", "3400");
        Material hinges = material(mainWarehouse, "DEMO | Cabinet Soft-Close Hinges", "Hardware", "pcs", "40", "80", "380");
        material(mainWarehouse, "DEMO | Upholstery Foam", "Upholstery", "m2", "45", "5", "850");
        material(mainWarehouse, "DEMO | Drawer Slide Pair", "Hardware", "pair", "30", "10", "1500");
        supplierMaterial("DEMO | Ceylon Hardwood Traders", oak, "85000");
        supplierMaterial("DEMO | Ceylon Hardwood Traders", ply, "4800");
        supplierMaterial("DEMO | Cabinet Hardware Distributors", hinges, "380");
        supplierMaterial("DEMO | Upholstery & Fabric House", lacquer, "3400");

        Customer lakeside = customer("DEMO | Lakeside Apartments", "0773020101", "lakeside-demo@example.com", "Rajagiriya");
        Customer perera = customer("DEMO | Perera Home Furnishings", "0773020102", "perera-demo@example.com", "Nugegoda");
        Customer green = customer("DEMO | Green Valley Resort", "0773020103", "green-demo@example.com", "Kandy");
        Customer horizon = customer("DEMO | Horizon Office Interiors", "0773020104", "horizon-demo@example.com", "Battaramulla");
        Customer walkin = customer("DEMO | Walk-in Enquiry Customer", "0773020105", "enquiry-demo@example.com", "Dehiwala");

        Product table = product("Solid Oak Dining Table");
        Product chair = product("Mahogany Dining Chair");
        Product patioChair = product("Stackable Plastic Chair");
        Product patioTable = product("Round Plastic Patio Table");
        Product desk = product("Compact Office Desk");

        quote(lakeside, "DEMO | Custom oak dining table 180×90×75 cm; 6 matching chairs; teak-tone stain; matte polyurethane finish; image references in product catalogue; installation included.", "189500", now.minusDays(4), now.plusDays(21), "APPROVED");
        quote(perera, "DEMO | Outdoor set: 1 round weather-resistant patio table and 8 stackable plastic chairs; colour white; delivery to Nugegoda.", "31700", now.minusDays(3), now.plusDays(18), "APPROVED");
        quote(green, "DEMO | 10 custom three-door wardrobes (180×60×210 cm), oak-look laminate, soft-close hinges; pending site measurements.", "1120000", now.minusDays(2), now.plusDays(28), "DRAFT");
        quote(horizon, "DEMO | 4 office desks, 4 ergonomic swivel chairs; walnut finish; deliver and assemble on site.", "288000", now.minusDays(1), now.plusDays(14), "DRAFT");
        quote(walkin, "DEMO | Preliminary inquiry for a compact wooden coffee table; no purchase commitment.", "29500", now, now.plusDays(10), "DRAFT");

        // Each demo order has traceable order items and invoices, not disconnected records.
        Order customOrder = order(lakeside, showroom, "CUSTOM", "189500", now.minusDays(3), now.plusDays(20));
        OrderProduct tableLine = line(customOrder, table, 1, "78500", "Solid oak top, 180×90×75 cm; matte finish; approved specification");
        line(customOrder, chair, 6, "18500", "Matching mahogany chairs with cream cushions");

        Order resaleOrder = order(perera, showroom, "STANDARD", "31700", now.minusDays(2), now.plusDays(8));
        line(resaleOrder, patioTable, 1, "8900", "Grey round patio table");
        line(resaleOrder, patioChair, 8, "2850", "White stackable plastic chairs");

        Order officeOrder = order(horizon, showroom, "CUSTOM", "158000", now.minusDays(1), now.plusDays(24));
        OrderProduct officeLine = line(officeOrder, desk, 4, "39500", "Timber-finish desks, cable ports and two drawers per unit");

        WorkOrder customWO = workOrder(customOrder, now.minusDays(2), now.plusDays(16), "IN_PROGRESS");
        WorkOrderItem customItem = workItem(customWO, tableLine, 1, "IN_PROGRESS");
        issueTimber(oak, customItem, "2");
        Job woodworking = job(customItem, "Cut and assemble solid oak table", now.minusDays(2), "IN_PROGRESS");
        ProductionStage cutting = stage(woodworking, "Timber cutting and preparation", now.minusDays(2), "COMPLETED", "Oak timber cut and dimension checked against approved drawing.");
        check(cutting, "PASSED", "Dimensions and edge quality checked; released to assembly.", now.minusDays(1));
        stage(woodworking, "Frame assembly and joinery", now.minusDays(1), "IN_PROGRESS", "Leg frame being assembled; joinery inspection pending.");
        stage(woodworking, "Sanding, stain and finishing", null, "PENDING", "Awaiting frame assembly approval.");

        WorkOrder officeWO = workOrder(officeOrder, now, now.plusDays(21), "PENDING");
        WorkOrderItem officeItem = workItem(officeWO, officeLine, 4, "PENDING");
        Job officeJob = job(officeItem, "Prepare office desk panels", now, "PENDING");
        stage(officeJob, "Panel sizing and edge banding", null, "PENDING", "Four desks; material issue required before starting.");

        Invoice customInvoice = invoice(customOrder, now.minusDays(1), now.plusDays(15));
        payment(customInvoice, "60000", "BANK_TRANSFER", now.minusDays(1));
        Invoice resaleInvoice = invoice(resaleOrder, now.minusDays(1), now.plusDays(10));
        payment(resaleInvoice, "31700", "CARD", now.minusDays(1));
        invoice(officeOrder, now, now.plusDays(21));

        delivery(customOrder, now.plusDays(19), "Lakeside Apartments, Rajagiriya, Sri Lanka");
        delivery(resaleOrder, now.plusDays(6), "Perera Home Furnishings, Nugegoda, Sri Lanka");
        System.out.println("[FurniFlow DEMO] Catalog, suppliers, customers, quotes, orders, production, invoicing and deliveries ready. Toggle furniflow.demo.enabled=false to disable seeding.");
    }

    private Material material(Warehouse warehouse, String name, String category, String unit,
        String opening, String minimum, String cost) {
        return materials.findAll().stream().filter(m -> name.equals(m.getMaterialName())).findFirst().orElseGet(() -> {
            Material m = new Material(); m.setMaterialName(name); m.setCategory(category);
            m.setWarehouse(warehouse); m.setUnit(unit); m.setStatus("ACTIVE");
            m.setQuantityInStock(BigDecimal.ZERO); m.setMinimumStockLevel(cash(minimum));
            m.setUnitCost(cash(cost)); m = materials.save(m);
            if (cash(opening).signum() > 0) {
                StockMovement receipt = new StockMovement(); receipt.setMovementType("STOCK_IN");
                receipt.setQuantity(cash(opening));
                receipt.setRemarks("DEMO opening stock receipt; sample inventory only");
                materialMovements.createStockMovement(m.getMaterialId(), receipt);
            }
            return m;
        });
    }
    private void supplierMaterial(String supplierName, Material material, String unitPrice) {
        Supplier supplier = suppliers.findAll().stream()
            .filter(x -> supplierName.equals(x.getSupplierName())).findFirst().orElseThrow();
        boolean exists = supplierMaterials.findAll().stream()
            .anyMatch(x -> supplier.getSupplierId().equals(x.getSupplier().getSupplierId()) &&
                material.getMaterialId().equals(x.getMaterial().getMaterialId()));
        if (!exists) {
            SupplierMaterial link = new SupplierMaterial(); link.setSupplier(supplier); link.setMaterial(material);
            link.setUnitPrice(cash(unitPrice)); link.setAvailabilityStatus("AVAILABLE");
            supplierMaterials.save(link);
        }
    }
    private void issueTimber(Material material, WorkOrderItem item, String quantity) {
        boolean posted = movementRecords.findByMaterial_MaterialIdOrderByMovementDateDesc(material.getMaterialId())
            .stream().anyMatch(x -> "STOCK_OUT".equals(x.getMovementType()) &&
                x.getWorkOrderItem()!=null && item.getWorkOrderItemId().equals(x.getWorkOrderItem().getWorkOrderItemId()));
        if (!posted) {
            StockMovement x = new StockMovement(); x.setMovementType("STOCK_OUT"); x.setQuantity(cash(quantity));
            x.setWorkOrderItem(item); x.setRemarks("DEMO issue of oak timber to the linked work-order item");
            materialMovements.createStockMovement(material.getMaterialId(), x);
        }
    }

    private Supplier supplier(String name, String contact, String phone, String email, String address) {
        return suppliers.findAll().stream().filter(x -> name.equals(x.getSupplierName())).findFirst().orElseGet(() -> {
            Supplier x = new Supplier(); x.setSupplierName(name); x.setContactPerson(contact);
            x.setPhone(phone); x.setEmail(email); x.setAddress(address);
            return suppliers.save(x);
        });
    }
    private Customer customer(String name, String phone, String email, String address) {
        return customers.findAll().stream().filter(x -> email.equals(x.getEmail())).findFirst().orElseGet(() -> {
            Customer x = new Customer(); x.setName(name); x.setPhone(phone);
            x.setEmail(email); x.setAddress(address);
            return customers.save(x);
        });
    }
    private Product product(String name) {
        return products.findAll().stream().filter(x -> name.equals(x.getProductName())).findFirst()
            .orElseThrow(() -> new IllegalStateException("Demo product missing: " + name));
    }
    private Quotation quote(Customer customer, String description, String total, LocalDate issued, LocalDate valid, String status) {
        return quotations.findAll().stream().filter(x -> description.equals(x.getFurnitureDetails())).findFirst().orElseGet(() -> {
            Quotation x = new Quotation(); x.setCustomer(customer); x.setQuotationDate(issued);
            x.setFurnitureDetails(description); x.setEstimatedPrice(cash(total));
            x.setValidUntil(valid); x.setStatus(status);
            String pic = description.contains("oak dining") ? "/catalog/oak-dining-table.jpg" :
                description.contains("Outdoor set") ? "/catalog/plastic-table.jpg" :
                description.contains("wardrobes") ? "/catalog/wardrobe.jpg" :
                description.contains("office desks") ? "/catalog/office-desk.jpg" : "/catalog/coffee-table.jpg";
            x.setReferenceImage(pic);
            x.setTermsAndConditions("Demo quotation · Prices in LKR. Valid until the stated date. Final dimensions and finishes must be approved before manufacture. Delivery subject to agreed schedule.");
            return quotations.save(x);
        });
    }
    private Order order(Customer customer, Showroom showroom, String type, String total, LocalDate placed, LocalDate required) {
        return orders.findAll().stream().filter(x -> x.getCustomer() != null && customer.getCustomerId().equals(x.getCustomer().getCustomerId()))
            .findFirst().orElseGet(() -> {
            Order x = new Order(); x.setCustomer(customer); x.setShowroom(showroom);
            x.setOrderDate(placed); x.setOrderType(type); x.setRequiredDate(required);
            x.setTotalAmount(cash(total)); x.setStatus("PENDING"); return orders.save(x);
        });
    }
    private OrderProduct line(Order order, Product product, int qty, String price, String description) {
        return orderProducts.findByOrderOrderId(order.getOrderId()).stream()
            .filter(x -> x.getProduct().getProductId().equals(product.getProductId())).findFirst().orElseGet(() -> {
            OrderProduct x = new OrderProduct(); x.setOrder(order); x.setProduct(product);
            x.setQuantity(qty); x.setUnitPrice(cash(price)); x.setCustomDetails(description);
            return orderProducts.save(x);
        });
    }
    private WorkOrder workOrder(Order order, LocalDate created, LocalDate planned, String status) {
        return workOrders.findAll().stream().filter(x -> x.getOrder().getOrderId().equals(order.getOrderId()))
            .findFirst().orElseGet(() -> {
            WorkOrder x = new WorkOrder(); x.setOrder(order); x.setCreatedDate(created);
            x.setPlannedCompletionDate(planned); x.setStatus(status); return workOrders.save(x);
        });
    }
    private WorkOrderItem workItem(WorkOrder workOrder, OrderProduct line, int qty, String status) {
        return workItems.findByWorkOrder_WorkOrderId(workOrder.getWorkOrderId()).stream()
            .filter(x -> x.getOrderProduct().getOrderProductId().equals(line.getOrderProductId()))
            .findFirst().orElseGet(() -> {
            WorkOrderItem x = new WorkOrderItem(); x.setWorkOrder(workOrder); x.setOrderProduct(line);
            x.setQuantity(qty); x.setStatus(status); return workItems.save(x);
        });
    }
    private Job job(WorkOrderItem item, String name, LocalDate start, String status) {
        return jobs.findByWorkOrderItem_WorkOrderItemId(item.getWorkOrderItemId()).stream()
            .filter(x -> name.equals(x.getJobName())).findFirst().orElseGet(() -> {
            Job x = new Job(); x.setWorkOrderItem(item); x.setJobName(name);
            x.setStartDate(start); x.setStatus(status); return jobs.save(x);
        });
    }
    private ProductionStage stage(Job job, String name, LocalDate start, String status, String notes) {
        return stages.findByJob_JobId(job.getJobId()).stream()
            .filter(x -> name.equals(x.getStageName())).findFirst().orElseGet(() -> {
            ProductionStage x = new ProductionStage(); x.setJob(job); x.setStageName(name);
            x.setStartDate(start); x.setStatus(status); x.setRemarks(notes);
            if ("COMPLETED".equals(status)) x.setEndDate(start.plusDays(1));
            return stages.save(x);
        });
    }
    private QualityCheck check(ProductionStage stage, String result, String notes, LocalDate date) {
        return qualityChecks.findByProductionStage_StageId(stage.getStageId()).stream()
            .findFirst().orElseGet(() -> {
            QualityCheck x = new QualityCheck(); x.setProductionStage(stage); x.setResult(result);
            x.setRemarks(notes); x.setCheckDate(date); return qualityChecks.save(x);
        });
    }
    private Invoice invoice(Order order, LocalDate date, LocalDate due) {
        return invoices.findByOrder_OrderId(order.getOrderId()).orElseGet(() -> {
            Invoice x = new Invoice(); x.setOrder(order); x.setInvoiceDate(date); x.setDueDate(due);
            x.setTotalAmount(order.getTotalAmount()); x.setStatus("UNPAID"); return invoices.save(x);
        });
    }
    private void payment(Invoice invoice, String amount, String method, LocalDate date) {
        if (!payments.findByInvoice_InvoiceId(invoice.getInvoiceId()).isEmpty()) return;
        if (invoice.getStatus().equals("PAID")) return;
        BigDecimal paymentAmount = cash(amount);
        BigDecimal alreadyPaid = payments.findByInvoice_InvoiceId(invoice.getInvoiceId()).stream()
            .map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (alreadyPaid.add(paymentAmount).compareTo(invoice.getTotalAmount()) > 0) return;
        Payment x = new Payment(); x.setInvoice(invoice); x.setAmount(paymentAmount);
        x.setPaymentDate(date); x.setPaymentMethod(method); payments.save(x);
        BigDecimal paid = alreadyPaid.add(paymentAmount);
        invoice.setStatus(paid.compareTo(invoice.getTotalAmount()) == 0 ? "PAID" : "PARTIALLY_PAID");
        invoices.save(invoice);
    }
    private Delivery delivery(Order order, LocalDate date, String address) {
        return deliveries.findByOrder_OrderId(order.getOrderId()).stream().findFirst().orElseGet(() -> {
            Delivery x = new Delivery(); x.setOrder(order); x.setDeliveryDate(date);
            x.setDeliveryAddress(address); x.setStatus("PENDING"); return deliveries.save(x);
        });
    }
}
