
package com.furniflow.controller;
import com.furniflow.dto.InventoryDashboardResponse;
import com.furniflow.dto.SalesDashboardResponse;
import com.furniflow.service.DashboardService;
import com.furniflow.dto.PaymentDashboardResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.furniflow.dto.ProductionDashboardResponse;
import com.furniflow.dto.DeliveryDashboardResponse;


@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/sales")
    public ResponseEntity<SalesDashboardResponse> getSalesDashboard() {
        return ResponseEntity.ok(
                dashboardService.getSalesDashboard()
        );
    }


@GetMapping("/production")
public ResponseEntity<ProductionDashboardResponse> getProductionDashboard() {

    return ResponseEntity.ok(
            dashboardService.getProductionDashboard()
    );
}


@GetMapping("/inventory")
public ResponseEntity<InventoryDashboardResponse> getInventoryDashboard() {

    return ResponseEntity.ok(
            dashboardService.getInventoryDashboard()
    );
}



@GetMapping("/payments")
public ResponseEntity<PaymentDashboardResponse> getPaymentDashboard() {

    return ResponseEntity.ok(
            dashboardService.getPaymentDashboard()
    );
}


@GetMapping("/deliveries")
public ResponseEntity<DeliveryDashboardResponse> getDeliveryDashboard() {

    return ResponseEntity.ok(
            dashboardService.getDeliveryDashboard()
    );
}



}
