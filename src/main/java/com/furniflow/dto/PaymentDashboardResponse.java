
package com.furniflow.dto;

import java.math.BigDecimal;
import java.util.Map;

public record PaymentDashboardResponse(
        Long totalInvoices,
        BigDecimal totalInvoicedAmount,
        BigDecimal totalPaymentsReceived,
        BigDecimal outstandingBalance,
        Map<String, Long> invoicesByStatus
) {}
