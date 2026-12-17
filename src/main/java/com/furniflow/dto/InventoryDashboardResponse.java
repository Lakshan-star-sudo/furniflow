
package com.furniflow.dto;

public record InventoryDashboardResponse(
        Long totalMaterials,
        Long lowStockMaterials,
        Long totalProducts,
        Long totalFinishedUnits
) {}
