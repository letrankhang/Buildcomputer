package com.buildpc.shop.controller;

import java.util.List;

import com.buildpc.common.web.PageResponse;
import com.buildpc.product.dto.ShelfSort;
import com.buildpc.shop.dto.CategoryFilters;
import com.buildpc.shop.dto.Comparison;
import com.buildpc.shop.dto.ProductCard;
import com.buildpc.shop.dto.ShopProduct;
import com.buildpc.shop.dto.VariantAvailability;
import com.buildpc.shop.service.AvailabilityService;
import com.buildpc.shop.service.CompareService;
import com.buildpc.shop.service.ShopService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ShopController {

    private final ShopService shop;
    private final AvailabilityService availability;
    private final CompareService comparisons;

    @GetMapping("/products")
    public PageResponse<ProductCard> products(
            @RequestParam(defaultValue = "") @Size(max = 120) String category,
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(required = false) @Size(max = 50) List<@Size(max = 120) String> brand,
            @RequestParam(required = false) @Min(0) Long minPrice,
            @RequestParam(required = false) @Min(0) Long maxPrice,
            @RequestParam(required = false) @Size(max = 50) List<@Size(max = 120) String> spec,
            @RequestParam(defaultValue = "NEWEST") ShelfSort sort,
            @RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "24") @Min(1) @Max(100) int size) {
        return shop.search(new ShopService.Search(category, q, brand == null ? List.of() : brand, minPrice, maxPrice,
                spec == null ? List.of() : spec, sort), page, size);
    }

    @GetMapping("/products/{slug}")
    public ShopProduct product(@PathVariable String slug) {
        return shop.product(slug);
    }

    @GetMapping("/products/compare")
    public Comparison compare(@RequestParam @Size(min = 1, max = 4) List<@NotNull Long> ids) {
        return comparisons.compare(ids);
    }

    @GetMapping("/products/availability")
    public List<VariantAvailability> availability(@RequestParam @Size(max = 100) List<Long> ids) {
        return availability.of(ids).entrySet().stream()
                .map(each -> new VariantAvailability(each.getKey(), each.getValue())).toList();
    }

    @GetMapping("/categories/{slug}/filters")
    public CategoryFilters filters(@PathVariable String slug) {
        return shop.filters(slug);
    }

    @GetMapping("/search/suggestions")
    public List<ProductCard> suggestions(
            @RequestParam @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q) {
        return shop.suggest(q);
    }
}
