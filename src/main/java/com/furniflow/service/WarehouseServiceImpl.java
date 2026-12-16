package com.furniflow.service;

import com.furniflow.entity.Warehouse;
import com.furniflow.exception.ResourceNotFoundException;
import com.furniflow.repository.WarehouseRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class WarehouseServiceImpl implements WarehouseService {

    private final WarehouseRepository warehouseRepository;

    public WarehouseServiceImpl(WarehouseRepository warehouseRepository) {
        this.warehouseRepository = warehouseRepository;
    }

    @Override
    public Warehouse createWarehouse(Warehouse warehouse) {

        if (warehouse.getWarehouseName() == null ||
                warehouse.getWarehouseName().trim().isEmpty()) {
            throw new RuntimeException("Warehouse name is required");
        }

        if (warehouse.getStatus() == null ||
                warehouse.getStatus().trim().isEmpty()) {
            warehouse.setStatus("ACTIVE");
        }

        return warehouseRepository.save(warehouse);
    }

    @Override
    public List<Warehouse> getAllWarehouses() {
        return warehouseRepository.findAll();
    }

    @Override
    public Warehouse getWarehouseById(Long id) {

        return warehouseRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Warehouse not found"));
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public Warehouse updateWarehouse(
            Long id,
            Warehouse warehouse) {

        Warehouse existing = warehouseRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Warehouse not found"));

        if (warehouse.getWarehouseName() != null) {
            existing.setWarehouseName(
                    warehouse.getWarehouseName());
        }

        if (warehouse.getLocation() != null) {
            existing.setLocation(
                    warehouse.getLocation());
        }

        if (warehouse.getStatus() != null) {
            if(!"ACTIVE".equals(warehouse.getStatus())&&locationBalances.existsByLocationKeyAndQuantityGreaterThan("WAREHOUSE:"+id,0))throw new IllegalArgumentException("Transfer all stock before deactivating this location");
            existing.setStatus(
                    warehouse.getStatus());
        }

        return warehouseRepository.save(existing);
    }

    @org.springframework.beans.factory.annotation.Autowired private com.furniflow.repository.LocationBalanceRepository locationBalances;
    @Override
    @org.springframework.transaction.annotation.Transactional(isolation=org.springframework.transaction.annotation.Isolation.READ_COMMITTED)
    public void deleteWarehouse(Long id) {

        Warehouse existing = warehouseRepository.findByIdForUpdate(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Warehouse not found"));

        if(locationBalances.existsByLocationKeyAndQuantityGreaterThan("WAREHOUSE:"+id,0))throw new IllegalArgumentException("Transfer all stock before deleting this location");
        warehouseRepository.delete(existing);
    }
}