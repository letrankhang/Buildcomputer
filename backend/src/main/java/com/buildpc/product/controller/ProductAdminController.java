package com.buildpc.product.controller;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.product.dto.ProductRequest;
import com.buildpc.product.dto.ProductResponse;
import com.buildpc.product.dto.ProductSummary;
import com.buildpc.product.dto.VariantRequest;
import com.buildpc.product.dto.VariantResponse;
import com.buildpc.product.service.ProductService;
import com.buildpc.product.service.VariantService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('product:write')")
@RequiredArgsConstructor
public class ProductAdminController {

    private final ProductService products;
    private final VariantService variants;

    @GetMapping("/products")
    public PageResponse<ProductSummary> search(
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(required = false) Long categoryId, @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return products.search(q, categoryId, active, page, size);
    }

    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable long id) {
        return products.get(id);
    }

    @PostMapping("/products")
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest body) {
        return products.create(body);
    }

    @PutMapping("/products/{id}")
    public ProductResponse update(@PathVariable long id, @Valid @RequestBody ProductRequest body) {
        return products.update(id, body);
    }

    @DeleteMapping("/products/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        products.delete(id);
    }

    @PostMapping("/products/{id}/variants")
    @ResponseStatus(HttpStatus.CREATED)
    public VariantResponse createVariant(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody VariantRequest body) {
        return variants.create(new Actor(me, http.getRemoteAddr()), id, body);
    }

    @PutMapping("/variants/{id}")
    public VariantResponse updateVariant(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody VariantRequest body) {
        return variants.update(new Actor(me, http.getRemoteAddr()), id, body);
    }

    @DeleteMapping("/variants/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteVariant(@PathVariable long id) {
        variants.delete(id);
    }
}
