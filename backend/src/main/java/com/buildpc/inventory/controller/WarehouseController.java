package com.buildpc.inventory.controller;

import java.util.List;

import com.buildpc.inventory.dto.WarehouseRequest;
import com.buildpc.inventory.dto.WarehouseResponse;
import com.buildpc.inventory.service.WarehouseService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/warehouses")
@RequiredArgsConstructor
public class WarehouseController {

    private final WarehouseService warehouses;

    @GetMapping
    @PreAuthorize("hasAuthority('stock:read')")
    public List<WarehouseResponse> all() {
        return warehouses.all();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('stock:approve')")
    public WarehouseResponse create(@Valid @RequestBody WarehouseRequest body) {
        return warehouses.create(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('stock:approve')")
    public WarehouseResponse update(@PathVariable long id, @Valid @RequestBody WarehouseRequest body) {
        return warehouses.update(id, body);
    }
}
