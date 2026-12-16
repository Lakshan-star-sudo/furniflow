
package com.furniflow.service;

import com.furniflow.dto.SalesDashboardResponse;
import com.furniflow.entity.Delivery;
import com.furniflow.dto.ProductionDashboardResponse;
import com.furniflow.dto.InventoryDashboardResponse;
import com.furniflow.dto.PaymentDashboardResponse;
import com.furniflow.dto.DeliveryDashboardResponse;

public interface DashboardService {


    SalesDashboardResponse getSalesDashboard();

    ProductionDashboardResponse getProductionDashboard();

    InventoryDashboardResponse getInventoryDashboard();

    PaymentDashboardResponse getPaymentDashboard();

    DeliveryDashboardResponse getDeliveryDashboard();
}
