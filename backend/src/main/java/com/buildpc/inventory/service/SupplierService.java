package com.buildpc.inventory.service;

import java.util.List;

import com.buildpc.inventory.dto.SupplierRequest;
import com.buildpc.inventory.dto.SupplierResponse;
import com.buildpc.inventory.entity.Supplier;
import com.buildpc.inventory.repository.SupplierRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SupplierService {

    private final SupplierRepository suppliers;

    @Transactional(readOnly = true)
    public List<SupplierResponse> all() {
        return suppliers.findAll(Sort.by("name", "id")).stream().map(SupplierService::toResponse).toList();
    }

    @Transactional
    public SupplierResponse create(SupplierRequest request) {
        return save(new Supplier(), request);
    }

    @Transactional
    public SupplierResponse update(long id, SupplierRequest request) {
        return save(find(id), request);
    }

    @Transactional
    public void delete(long id) {
        suppliers.delete(find(id));
        try {
            suppliers.flush();
        } catch (DataIntegrityViolationException e) {
            throw InventoryException.conflict("SUPPLIER_IN_USE", "Nhà cung cấp đã có phiếu nhập. Hãy ngừng dùng thay vì xóa");
        }
    }

    private SupplierResponse save(Supplier supplier, SupplierRequest request) {
        supplier.setName(request.name().strip());
        supplier.setPhone(request.phone().strip());
        supplier.setEmail(request.email().strip());
        supplier.setAddress(request.address().strip());
        supplier.setNote(request.note().strip());
        supplier.setActive(request.active());
        return toResponse(suppliers.save(supplier));
    }

    private Supplier find(long id) {
        return suppliers.findById(id).orElseThrow(() -> InventoryException.notFound("nhà cung cấp này"));
    }

    private static SupplierResponse toResponse(Supplier supplier) {
        return new SupplierResponse(supplier.getId(), supplier.getName(), supplier.getPhone(), supplier.getEmail(),
                supplier.getAddress(), supplier.getNote(), supplier.isActive());
    }
}
