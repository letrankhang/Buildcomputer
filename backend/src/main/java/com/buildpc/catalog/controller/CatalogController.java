package com.buildpc.catalog.controller;

import java.util.List;

import com.buildpc.catalog.dto.BrandResponse;
import com.buildpc.catalog.dto.CategoryNode;
import com.buildpc.catalog.service.BrandService;
import com.buildpc.catalog.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CatalogController {

    private final CategoryService categories;
    private final BrandService brands;

    @GetMapping("/categories")
    public List<CategoryNode> categories() {
        return categories.tree();
    }

    @GetMapping("/brands")
    public List<BrandResponse> brands() {
        return brands.visible();
    }
}
