
package com.furniflow.service;

import com.furniflow.dto.SalesDashboardResponse;
import com.furniflow.entity.Delivery;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.OrderRepository;
import com.furniflow.dto.ProductionDashboardResponse;
import com.furniflow.repository.WorkOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.furniflow.repository.JobRepository;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;
import com.furniflow.repository.QualityCheckRepository;
import com.furniflow.dto.InventoryDashboardResponse;
import com.furniflow.repository.MaterialRepository;
import com.furniflow.repository.ProductRepository;
import com.furniflow.dto.PaymentDashboardResponse;
import com.furniflow.repository.InvoiceRepository;
import com.furniflow.repository.PaymentRepository;

import com.furniflow.dto.DeliveryDashboardResponse;
import com.furniflow.repository.DeliveryRepository;




@Service
public class DashboardServiceImpl implements DashboardService {

    private final OrderRepository orderRepository;
private final WorkOrderRepository workOrderRepository;
private final JobRepository jobRepository;
private final QualityCheckRepository qualityCheckRepository;
private final MaterialRepository materialRepository;
private final ProductRepository productRepository;
private final InvoiceRepository invoiceRepository;
private final PaymentRepository paymentRepository;
private final DeliveryRepository deliveryRepository;



public DashboardServiceImpl(
        OrderRepository orderRepository,
        WorkOrderRepository workOrderRepository,
        JobRepository jobRepository,
        QualityCheckRepository qualityCheckRepository,
        MaterialRepository materialRepository,
        ProductRepository productRepository,
        InvoiceRepository invoiceRepository,
        PaymentRepository paymentRepository,
        DeliveryRepository deliveryRepository) {

    this.orderRepository = orderRepository;
    this.workOrderRepository = workOrderRepository;
    this.jobRepository = jobRepository;
    this.qualityCheckRepository = qualityCheckRepository;
    this.materialRepository = materialRepository;
    this.productRepository = productRepository;
    this.invoiceRepository = invoiceRepository;
    this.paymentRepository = paymentRepository;
    this.deliveryRepository = deliveryRepository;
}




    @Override
    @Transactional(readOnly = true)
    public SalesDashboardResponse getSalesDashboard() {

        Long totalOrders = orderRepository.count();

        BigDecimal totalOrderValue =
                orderRepository.getTotalOrderValue();

        Map<String, Long> ordersByStatus = new LinkedHashMap<>();

        for (Object[] row : orderRepository.countOrdersByStatus()) {
            String status = (String) row[0];
            Long count = (Long) row[1];

            ordersByStatus.put(status, count);
        }

        return new SalesDashboardResponse(
                totalOrders,
                totalOrderValue,
                ordersByStatus
        );
    }




@Override
@Transactional(readOnly = true)
public ProductionDashboardResponse getProductionDashboard() {

    Long totalWorkOrders = workOrderRepository.count();

    Map<String, Long> workOrdersByStatus = new LinkedHashMap<>();

    for (Object[] row : workOrderRepository.countWorkOrdersByStatus()) {
        String status = (String) row[0];
        Long count = (Long) row[1];
        workOrdersByStatus.put(status, count);
    }

    Long totalJobs = jobRepository.count();

    Map<String, Long> jobsByStatus = new LinkedHashMap<>();

    for (Object[] row : jobRepository.countJobsByStatus()) {
        String status = (String) row[0];
        Long count = (Long) row[1];
        jobsByStatus.put(status, count);
    }

    Long totalQualityChecks = qualityCheckRepository.count();

    Map<String, Long> qualityChecksByResult = new LinkedHashMap<>();

    for (Object[] row :
            qualityCheckRepository.countQualityChecksByResult()) {

        String result = (String) row[0];
        Long count = (Long) row[1];

        qualityChecksByResult.put(result, count);
    }

    return new ProductionDashboardResponse(
            totalWorkOrders,
            workOrdersByStatus,
            totalJobs,
            jobsByStatus,
            totalQualityChecks,
            qualityChecksByResult
    );
}



@Override
@Transactional(readOnly = true)
public InventoryDashboardResponse getInventoryDashboard() {

    long totalMaterials = materialRepository.count();

    long lowStockMaterials =
            materialRepository.findLowStockMaterials().size();

    long totalProducts = productRepository.count();

    Long totalFinishedUnits =
            productRepository.getTotalFinishedUnits();

    return new InventoryDashboardResponse(
            totalMaterials,
            lowStockMaterials,
            totalProducts,
            totalFinishedUnits
    );
}


@Override
@Transactional(readOnly = true)
public PaymentDashboardResponse getPaymentDashboard() {

    long totalInvoices = invoiceRepository.count();

    BigDecimal totalInvoicedAmount =
            invoiceRepository.getTotalInvoicedAmount();

    BigDecimal totalPaymentsReceived =
            paymentRepository.getTotalPaymentsReceived();

    BigDecimal outstandingBalance =
            totalInvoicedAmount.subtract(totalPaymentsReceived);

    Map<String, Long> invoicesByStatus = new LinkedHashMap<>();

    for (Object[] row : invoiceRepository.countInvoicesByStatus()) {
        String status = (String) row[0];
        Long count = (Long) row[1];

        invoicesByStatus.put(status, count);
    }

    return new PaymentDashboardResponse(
            totalInvoices,
            totalInvoicedAmount,
            totalPaymentsReceived,
            outstandingBalance,
            invoicesByStatus
    );
}


@Override
@Transactional(readOnly = true)
public DeliveryDashboardResponse getDeliveryDashboard() {

    long totalDeliveries = deliveryRepository.count();

    Map<String, Long> deliveriesByStatus = new LinkedHashMap<>();

    for (Object[] row : deliveryRepository.countDeliveriesByStatus()) {

        String status = (String) row[0];
        Long count = (Long) row[1];

        deliveriesByStatus.put(status, count);
    }

    return new DeliveryDashboardResponse(
            totalDeliveries,
            deliveriesByStatus
    );
}




}
