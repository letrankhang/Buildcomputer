package com.buildpc.catalog.controller;

import java.util.List;

import com.buildpc.catalog.dto.BrandRequest;
import com.buildpc.catalog.dto.BrandResponse;
import com.buildpc.catalog.dto.CategoryRequest;
import com.buildpc.catalog.dto.CategoryResponse;
import com.buildpc.catalog.dto.CreateSpecRequest;
import com.buildpc.catalog.dto.SpecRequest;
import com.buildpc.catalog.dto.SpecResponse;
import com.buildpc.catalog.service.BrandService;
import com.buildpc.catalog.service.CategoryService;
import com.buildpc.catalog.service.SpecService;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('product:write')")
@RequiredArgsConstructor
public class CatalogAdminController {

    private final CategoryService categories;
    private final BrandService brands;
    private final SpecService specs;

    @GetMapping("/categories")
    public List<CategoryResponse> categoryList() {
        return categories.all();
    }

    @PostMapping("/categories")
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse createCategory(@Valid @RequestBody CategoryRequest body) {
        return categories.create(body);
    }

    @PutMapping("/categories/{id}")
    public CategoryResponse updateCategory(@PathVariable long id, @Valid @RequestBody CategoryRequest body) {
        return categories.update(id, body);
    }

    @DeleteMapping("/categories/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteCategory(@PathVariable long id) {
        categories.delete(id);
    }

    @GetMapping("/brands")
    public List<BrandResponse> brandList() {
        return brands.all();
    }

    @PostMapping("/brands")
    @ResponseStatus(HttpStatus.CREATED)
    public BrandResponse createBrand(@Valid @RequestBody BrandRequest body) {
        return brands.create(body);
    }

    @PutMapping("/brands/{id}")
    public BrandResponse updateBrand(@PathVariable long id, @Valid @RequestBody BrandRequest body) {
        return brands.update(id, body);
    }

    @DeleteMapping("/brands/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBrand(@PathVariable long id) {
        brands.delete(id);
    }

    @GetMapping("/spec-definitions")
    public List<SpecResponse> specList(@RequestParam long categoryId) {
        return specs.ofCategory(categoryId);
    }

    @PostMapping("/spec-definitions")
    @ResponseStatus(HttpStatus.CREATED)
    public SpecResponse createSpec(@Valid @RequestBody CreateSpecRequest body) {
        return specs.create(body);
    }

    @PutMapping("/spec-definitions/{id}")
    public SpecResponse updateSpec(@PathVariable long id, @Valid @RequestBody SpecRequest body) {
        return specs.update(id, body);
    }

    @DeleteMapping("/spec-definitions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteSpec(@PathVariable long id) {
        specs.delete(id);
    }
}
