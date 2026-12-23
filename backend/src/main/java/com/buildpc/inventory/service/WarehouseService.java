package com.buildpc.inventory.service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.buildpc.inventory.dto.WarehouseRequest;
import com.buildpc.inventory.dto.WarehouseResponse;
import com.buildpc.inventory.entity.Warehouse;
import com.buildpc.inventory.repository.WarehouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WarehouseService {

    private final WarehouseRepository warehouses;

    @Transactional(readOnly = true)
    public List<WarehouseResponse> all() {
        return warehouses.findAll(Sort.by("id")).stream().map(WarehouseService::toResponse).toList();
    }

    @Transactional
    public WarehouseResponse create(WarehouseRequest request) {
        return save(new Warehouse(), request);
    }

    @Transactional
    public WarehouseResponse update(long id, WarehouseRequest request) {
        return save(find(id), request);
    }

    long mainId() {
        return warehouses.findFirstByOrderByIdAsc().orElseThrow().getId();
    }

    String name(long id) {
        return find(id).getName();
    }

    Map<Long, String> names() {
        return warehouses.findAll().stream().collect(Collectors.toMap(Warehouse::getId, Warehouse::getName));
    }

    private Warehouse find(long id) {
        return warehouses.findById(id).orElseThrow(() -> InventoryException.notFound("kho này"));
    }

    private WarehouseResponse save(Warehouse warehouse, WarehouseRequest request) {
        warehouse.setName(request.name().strip());
        warehouse.setAddress(request.address().strip());
        try {
            return toResponse(warehouses.saveAndFlush(warehouse));
        } catch (DataIntegrityViolationException e) {
            throw InventoryException.conflict("WAREHOUSE_EXISTS", "Đã có kho tên này. Hãy đặt tên khác");
        }
    }

    private static WarehouseResponse toResponse(Warehouse warehouse) {
        return new WarehouseResponse(warehouse.getId(), warehouse.getName(), warehouse.getAddress());
    }
}
