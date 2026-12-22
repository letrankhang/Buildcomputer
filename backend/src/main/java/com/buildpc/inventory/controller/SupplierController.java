package com.buildpc.inventory.controller;

import java.util.List;

import com.buildpc.inventory.dto.SupplierRequest;
import com.buildpc.inventory.dto.SupplierResponse;
import com.buildpc.inventory.service.SupplierService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/suppliers")
@RequiredArgsConstructor
public class SupplierController {

    private final SupplierService suppliers;

    @GetMapping
    @PreAuthorize("hasAnyAuthority('supplier:write', 'stock:write')")
    public List<SupplierResponse> all() {
        return suppliers.all();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('supplier:write')")
    public SupplierResponse create(@Valid @RequestBody SupplierRequest body) {
        return suppliers.create(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('supplier:write')")
    public SupplierResponse update(@PathVariable long id, @Valid @RequestBody SupplierRequest body) {
        return suppliers.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('supplier:write')")
    public void delete(@PathVariable long id) {
        suppliers.delete(id);
    }
}
