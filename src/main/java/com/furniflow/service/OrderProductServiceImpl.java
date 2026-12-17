package com.furniflow.service;

import com.furniflow.entity.Order;
import com.furniflow.entity.OrderProduct;
import com.furniflow.entity.Product;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.OrderProductRepository;
import com.furniflow.repository.OrderRepository;
import com.furniflow.repository.ProductRepository;
import com.furniflow.repository.InvoiceRepository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class OrderProductServiceImpl implements OrderProductService {

    private final OrderProductRepository orderProductRepository;
    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final InvoiceRepository invoiceRepository;

    public OrderProductServiceImpl(
            OrderProductRepository orderProductRepository,
            OrderRepository orderRepository,
            ProductRepository productRepository,
            InvoiceRepository invoiceRepository) {

        this.orderProductRepository = orderProductRepository;
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        this.invoiceRepository = invoiceRepository;
    }

    private void ensureDraftOrder(Order order) {
        if(order.getQuotation()!=null)throw new IllegalArgumentException("Quoted order lines are locked; create a revised quotation");
        if (!"PENDING".equals(order.getStatus()) || invoiceRepository.existsByOrder_OrderId(order.getOrderId())) {
            throw new IllegalArgumentException("Order items are locked after confirmation or invoicing. Use an authorised amendment instead.");
        }
    }

    @Override
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public OrderProduct addOrderProduct(OrderProduct orderProduct) {

        if (orderProduct.getOrder() == null ||
                orderProduct.getOrder().getOrderId() == null) {
            throw new RuntimeException("Order is required");
        }

        if (orderProduct.getProduct() == null ||
                orderProduct.getProduct().getProductId() == null) {
            throw new RuntimeException("Product is required");
        }

        if (orderProduct.getQuantity() == null ||
                orderProduct.getQuantity() <= 0) {
            throw new RuntimeException(
                    "Quantity must be greater than zero");
        }

        Order order = orderRepository
                .findByIdForUpdate(orderProduct.getOrder().getOrderId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Order not found"));

        ensureDraftOrder(order);

        Product product = productRepository
                .findById(orderProduct.getProduct().getProductId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found"));

        if (orderProduct.getUnitPrice() == null) {
            orderProduct.setUnitPrice(product.getStandardPrice());
        }

        if (orderProduct.getUnitPrice()
                .compareTo(BigDecimal.ZERO) < 0) {

            throw new RuntimeException(
                    "Unit price cannot be negative");
        }

        SalesTerms.line(product.getProductId(),orderProduct.getQuantity(),orderProduct.getUnitPrice());
        orderProduct.setOrder(order);
        orderProduct.setProduct(product);

        OrderProduct saved =
                orderProductRepository.save(orderProduct);

        updateOrderTotal(order);

        return saved;
    }

    @Override
    public List<OrderProduct> getAllOrderProducts() {
        return orderProductRepository.findAll();
    }

    @Override
    public List<OrderProduct> getOrderProductsByOrderId(
            Long orderId) {

        if (!orderRepository.existsById(orderId)) {
            throw new ResourceNotFoundException("Order not found");
        }

        return orderProductRepository
                .findByOrderOrderId(orderId);
    }

    @Override
    public OrderProduct getOrderProductById(Long id) {

        return orderProductRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Order product not found"));
    }

    @Override
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public OrderProduct updateOrderProduct(
            Long id,
            OrderProduct orderProduct) {

        OrderProduct existing =
                orderProductRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order product not found"));

        Order lockedOrder=orderRepository.findByIdForUpdate(existing.getOrder().getOrderId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        ensureDraftOrder(lockedOrder);

        if (orderProduct.getQuantity() != null) {

            if (orderProduct.getQuantity() <= 0) {
                throw new RuntimeException(
                        "Quantity must be greater than zero");
            }

            existing.setQuantity(orderProduct.getQuantity());
        }

        if (orderProduct.getUnitPrice() != null) {

            if (orderProduct.getUnitPrice()
                    .compareTo(BigDecimal.ZERO) < 0) {

                throw new RuntimeException(
                        "Unit price cannot be negative");
            }

            existing.setUnitPrice(orderProduct.getUnitPrice());
        }

        if (orderProduct.getCustomDetails() != null) {
            existing.setCustomDetails(
                    orderProduct.getCustomDetails());
        }

        SalesTerms.line(existing.getProduct().getProductId(),existing.getQuantity(),existing.getUnitPrice());
        OrderProduct saved =
                orderProductRepository.save(existing);

        updateOrderTotal(lockedOrder);

        return saved;
    }

    @Override
    @Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteOrderProduct(Long id) {

        OrderProduct existing =
                orderProductRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException(
                                        "Order product not found"));

        Order order=orderRepository.findByIdForUpdate(existing.getOrder().getOrderId()).orElseThrow(()->new ResourceNotFoundException("Order not found"));
        ensureDraftOrder(order);

        orderProductRepository.delete(existing);

        updateOrderTotal(order);
    }

    private void updateOrderTotal(Order order) {

        List<OrderProduct> items =
                orderProductRepository
                        .findByOrderOrderId(order.getOrderId());

        BigDecimal total = BigDecimal.ZERO;

        for (OrderProduct item : items) {

            BigDecimal lineTotal =
                    item.getUnitPrice()
                            .multiply(
                                    BigDecimal.valueOf(
                                            item.getQuantity()));

            total = total.add(lineTotal);
        }

        order.setTotalAmount(total.add(SalesTerms.fee(order.getFulfillmentMethod(),order.getDeliveryCharge())));

        orderRepository.save(order);
    }
}