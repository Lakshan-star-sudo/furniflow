package com.furniflow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record CompleteSalesOrderRequest(
    Long customerId, Long showroomId, Long quotationId,
    LocalDate orderDate, LocalDate requiredDate, String orderType,
    List<Item> items, String fulfillmentMethod, BigDecimal deliveryCharge
) {
    public CompleteSalesOrderRequest(Long customerId,Long showroomId,Long quotationId,LocalDate orderDate,LocalDate requiredDate,String orderType,List<Item> items){this(customerId,showroomId,quotationId,orderDate,requiredDate,orderType,items,null,null);}
    public record Item(Long productId, Integer quantity, BigDecimal unitPrice, String customDetails) {}
}
