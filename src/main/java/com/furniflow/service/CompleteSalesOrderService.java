package com.furniflow.service;

import com.furniflow.dto.CompleteSalesOrderRequest;
import com.furniflow.dto.CompleteSalesOrderResponse;
import com.furniflow.entity.*;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

@Service
public class CompleteSalesOrderService {
    private final OrderRepository orders;
    private final OrderProductRepository items;
    private final ProductRepository products;
    private final CustomerRepository customers;
    private final ShowroomRepository showrooms;
    private final QuotationRepository quotations;

    public CompleteSalesOrderService(OrderRepository orders, OrderProductRepository items,
            ProductRepository products, CustomerRepository customers,
            ShowroomRepository showrooms, QuotationRepository quotations) {
        this.orders = orders; this.items = items; this.products = products;
        this.customers = customers; this.showrooms = showrooms; this.quotations = quotations;
    }

    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public CompleteSalesOrderResponse create(CompleteSalesOrderRequest request) {
        if (request == null || request.customerId() == null || request.showroomId() == null)
            throw new IllegalArgumentException("Customer and showroom are required");
        if (request.quotationId()==null && (request.items() == null || request.items().isEmpty()))
            throw new IllegalArgumentException("Add at least one furniture item");
        if (request.items()!=null && request.items().size() > 100)
            throw new IllegalArgumentException("Maximum 100 items per order");
        Customer customer = customers.findById(request.customerId()).orElseThrow(() ->
            new ResourceNotFoundException("Customer not found"));
        Showroom showroom = showrooms.findById(request.showroomId()).orElseThrow(() ->
            new ResourceNotFoundException("Showroom not found"));
        LocalDate orderDate = request.orderDate() == null ? LocalDate.now() : request.orderDate();
        if (request.requiredDate() == null || request.requiredDate().isBefore(orderDate))
            throw new IllegalArgumentException("Required date must be on or after order date");
        String type = request.orderType();
        if (!"CUSTOM".equals(type) && !"STANDARD".equals(type))
            throw new IllegalArgumentException("Order type must be CUSTOM or STANDARD");
        Quotation quotation = null;
        if (request.quotationId() != null) {
            quotation = quotations.findByIdForUpdate(request.quotationId()).orElseThrow(() ->
                new ResourceNotFoundException("Quotation not found"));
            if (!"APPROVED".equals(quotation.getStatus()))
                throw new IllegalArgumentException("Only approved quotations can be linked");
            if (!quotation.getCustomer().getCustomerId().equals(customer.getCustomerId()))
                throw new IllegalArgumentException("Quotation belongs to another customer");
            if (quotation.getValidUntil().isBefore(orderDate)||quotation.getValidUntil().isBefore(LocalDate.now()))
                throw new IllegalArgumentException("Quotation has expired as of order date");
            if (orders.existsByQuotation_QuotationId(request.quotationId()))
                throw new IllegalArgumentException("Quotation is already linked to another order");
        }
        String method=SalesTerms.method(request.fulfillmentMethod());
        BigDecimal fee=SalesTerms.fee(method,request.deliveryCharge());
        List<CompleteSalesOrderRequest.Item> source=request.items();
        if(quotation!=null && quotation.getLines()!=null && !quotation.getLines().isEmpty()){
            method=SalesTerms.method(quotation.getFulfillmentMethod());
            fee=SalesTerms.fee(method,quotation.getDeliveryCharge());
            if(request.fulfillmentMethod()!=null&&!method.equals(request.fulfillmentMethod()) || request.deliveryCharge()!=null&&fee.compareTo(request.deliveryCharge())!=0)
                throw new IllegalArgumentException("Approved quotation terms are locked; create a revised quotation for approval");
            source=quotation.getLines().stream().map(l->new CompleteSalesOrderRequest.Item(l.getProductId(),l.getQuantity(),l.getUnitPrice(),l.getCustomDetails())).toList();
            if(request.items()!=null&&!request.items().isEmpty()){
                if(source.size()!=request.items().size())throw new IllegalArgumentException("Approved quotation lines are locked");
                for(int i=0;i<source.size();i++){
                    var a=source.get(i);var b=request.items().get(i);
                    if(b==null||!Objects.equals(a.productId(),b.productId())||!Objects.equals(a.quantity(),b.quantity())||b.unitPrice()==null||a.unitPrice().compareTo(b.unitPrice())!=0||!Objects.equals(Objects.toString(a.customDetails(),""),Objects.toString(b.customDetails(),"")))throw new IllegalArgumentException("Approved quotation lines are locked; create a revised quotation for approval");
                }
            }
        }
        if(source==null||source.isEmpty()||source.size()>100)throw new IllegalArgumentException("Add at least one furniture item");
        record Validated(Product product, int quantity, BigDecimal unitPrice, String customDetails) {}
        List<Validated> checked = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (CompleteSalesOrderRequest.Item item : source) {
            if (item == null || item.productId() == null || item.quantity() == null || item.quantity() < 1)
                throw new IllegalArgumentException("Select a product and positive quantity for every line");
            if (item.quantity() > 10000) throw new IllegalArgumentException("Quantity exceeds permitted limit");
            Product product = products.findById(item.productId()).orElseThrow(() ->
                new ResourceNotFoundException("Product not found: " + item.productId()));
            BigDecimal price = item.unitPrice() == null ? product.getStandardPrice() : item.unitPrice();
            if (price == null || price.signum() < 0 || price.scale() > 2)
                throw new IllegalArgumentException("Invalid unit price for " + product.getProductName());
            total = total.add(SalesTerms.line(item.productId(),item.quantity(),price));
            checked.add(new Validated(product, item.quantity(), price, item.customDetails()));
        }
        total=SalesTerms.total(total,fee);
        if(quotation!=null && total.compareTo(quotation.getEstimatedPrice())!=0)throw new IllegalArgumentException("Order total must match the approved quotation; create and approve a revised quotation for price changes");
        Order order = new Order();
        order.setCustomer(customer); order.setShowroom(showroom); order.setQuotation(quotation);
        order.setOrderDate(orderDate); order.setRequiredDate(request.requiredDate());
        order.setOrderType(type); order.setStatus("PENDING"); order.setTotalAmount(total); order.setFulfillmentMethod(method);order.setDeliveryCharge(fee);
        orders.saveAndFlush(order);
        List<CompleteSalesOrderResponse.Line> responseLines = new ArrayList<>();
        for (Validated row : checked) {
            OrderProduct line = new OrderProduct();
            line.setOrder(order); line.setProduct(row.product());
            line.setQuantity(row.quantity()); line.setUnitPrice(row.unitPrice());
            line.setCustomDetails(row.customDetails());
            items.save(line);
            responseLines.add(new CompleteSalesOrderResponse.Line(line.getOrderProductId(),
                row.product().getProductId(), row.product().getProductName(),
                row.quantity(), row.unitPrice(), row.unitPrice().multiply(BigDecimal.valueOf(row.quantity()))));
        }
        return new CompleteSalesOrderResponse(order.getOrderId(), customer.getName(),
            order.getStatus(), total, quotation == null ? null : quotation.getQuotationId(), responseLines);
    }
}
