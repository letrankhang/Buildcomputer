package com.buildpc.product.service;

import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.buildpc.catalog.dto.BrandResponse;
import com.buildpc.catalog.dto.CategoryResponse;
import com.buildpc.catalog.service.BrandService;
import com.buildpc.catalog.service.CategoryService;
import com.buildpc.catalog.service.Slugs;
import com.buildpc.catalog.service.SpecService;
import com.buildpc.common.web.PageResponse;
import com.buildpc.product.dto.ProductRequest;
import com.buildpc.product.dto.ProductResponse;
import com.buildpc.product.dto.ProductSummary;
import com.buildpc.product.entity.Product;
import com.buildpc.product.entity.ProductVariant;
import com.buildpc.product.entity.SlugHistory;
import com.buildpc.product.repository.ProductRepository;
import com.buildpc.product.repository.ProductVariantRepository;
import com.buildpc.product.repository.SlugHistoryRepository;
import com.buildpc.common.pages.PageRefresh;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository products;
    private final ProductVariantRepository variants;
    private final SlugHistoryRepository oldSlugs;
    private final CategoryService categories;
    private final BrandService brands;
    private final SpecService specs;
    private final ProductImageService images;
    private final SearchTexts searchTexts;
    private final PageRefresh pages;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<ProductSummary> search(String text, Long categoryId, Boolean active, int page, int size) {
        var pattern = "%" + text.strip().toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1") + "%";
        var allCategories = categories.all();
        var wanted = allCategories.stream()
                .filter(category -> category.id().equals(categoryId)
                        || categoryId != null && categoryId.equals(category.parentId()))
                .map(CategoryResponse::id)
                .toList();
        var found = products.search(pattern, categoryId == null, wanted, active,
                PageRequest.of(page, size, Sort.by("id").descending()));
        var categoryNames = allCategories.stream()
                .collect(Collectors.toMap(CategoryResponse::id, CategoryResponse::name));
        var brandNames = brands.all().stream().collect(Collectors.toMap(BrandResponse::id, BrandResponse::name));
        var ofProduct = variants.findByProductIdIn(found.map(Product::getId).getContent()).stream()
                .collect(Collectors.groupingBy(variant -> variant.getProduct().getId()));
        var now = clock.instant();
        var items = found.map(product -> {
            var own = ofProduct.getOrDefault(product.getId(), List.of());
            var lowest = own.stream().filter(ProductVariant::isActive).map(variant -> variant.priceAt(now))
                    .min(Long::compare).orElse(null);
            return new ProductSummary(product.getId(), product.getName(), categoryNames.get(product.getCategoryId()),
                    brandNames.get(product.getBrandId()), own.size(), lowest, product.isActive());
        }).getContent();
        return new PageResponse<>(items, page, size, found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public ProductResponse get(long id) {
        return toResponse(products.findById(id).orElseThrow(ProductService::missing));
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        var product = new Product();
        product.setCreatedAt(clock.instant());
        return save(product, request);
    }

    @Transactional
    public ProductResponse update(long id, ProductRequest request) {
        var product = products.lockById(id).orElseThrow(ProductService::missing);
        if (!Objects.equals(request.version(), product.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(Product.class, id);
        }
        return save(product, request);
    }

    @Transactional
    public void delete(long id) {
        var product = products.lockById(id).orElseThrow(ProductService::missing);
        images.deleteAll(id);
        try {
            variants.deleteAll(variants.findByProductIdOrderByPositionAscIdAsc(id));
            products.delete(product);
            products.flush();
            pages.afterCommit();
        } catch (DataIntegrityViolationException e) {
            throw ProductException.conflict("PRODUCT_IN_USE", "Sản phẩm đã phát sinh giao dịch. Hãy ẩn thay vì xóa");
        }
    }

    private ProductResponse save(Product product, ProductRequest request) {
        requireCategoryAndBrand(product, request);
        if (request.active() && !product.isActive()
                && (product.getId() == null || !variants.existsByProductIdAndActiveTrue(product.getId()))) {
            throw ProductException.conflict("PRODUCT_NOT_READY", "Cần ít nhất một biến thể đang bán mới hiện được");
        }
        changeSlug(product, Slugs.choose(request.slug(), request.name()));
        product.setCategoryId(request.categoryId());
        product.setBrandId(request.brandId());
        product.setName(request.name().strip());
        product.setDescription(request.description().strip());
        product.setWarrantyMonths(request.warrantyMonths());
        product.setWarrantyPolicy(request.warrantyPolicy().strip());
        product.setActive(request.active());
        try {
            products.saveAndFlush(product);
        } catch (DataIntegrityViolationException e) {
            throw slugTaken();
        }
        searchTexts.rewrite(product.getId());
        pages.afterCommit();
        return toResponse(product);
    }

    private void requireCategoryAndBrand(Product product, ProductRequest request) {
        if (brands.all().stream().noneMatch(brand -> brand.id().equals(request.brandId()))) {
            throw ProductException.notFound("thương hiệu này");
        }
        if (product.getId() == null || !request.categoryId().equals(product.getCategoryId())) {
            var own = product.getId() == null ? List.<ProductVariant>of()
                    : variants.findByProductIdOrderByPositionAscIdAsc(product.getId());
            specs.ofCategory(request.categoryId());
            if (own.stream().anyMatch(variant -> !specs.check(request.categoryId(), variant.getSpecs()).isEmpty())) {
                throw ProductException.conflict("CATEGORY_SPECS_DIFFER",
                        "Thông số của các biến thể không hợp với danh mục mới. Hãy tạo sản phẩm mới ở danh mục đó");
            }
        }
    }

    private void changeSlug(Product product, String slug) {
        if (slug.equals(product.getSlug())) {
            return;
        }
        var id = product.getId() == null ? 0 : product.getId();
        var former = oldSlugs.findById(slug);
        if (products.existsBySlugAndIdNot(slug, id) || former.isPresent() && former.get().getProductId() != id) {
            throw slugTaken();
        }
        former.ifPresent(oldSlugs::delete);
        if (product.getSlug() != null) {
            var old = new SlugHistory();
            old.setSlug(product.getSlug());
            old.setProductId(id);
            oldSlugs.save(old);
        }
        product.setSlug(slug);
    }

    private ProductResponse toResponse(Product product) {
        var now = clock.instant();
        var own = variants.findByProductIdOrderByPositionAscIdAsc(product.getId()).stream()
                .map(variant -> VariantService.toResponse(variant, now))
                .toList();
        return new ProductResponse(product.getId(), product.getCategoryId(), product.getBrandId(), product.getName(),
                product.getSlug(), product.getDescription(), product.getWarrantyMonths(), product.getWarrantyPolicy(),
                product.isActive(), product.getVersion(), own,
                images.of(product.getId()));
    }

    @Transactional(readOnly = true)
    public Optional<ProductResponse> findVisible(String slug) {
        return products.findBySlug(slug)
                .or(() -> oldSlugs.findById(slug).flatMap(old -> products.findById(old.getProductId())))
                .filter(Product::isActive)
                .map(this::toResponse);
    }

    static ProductException missing() {
        return ProductException.notFound("sản phẩm này");
    }

    private static ProductException slugTaken() {
        return ProductException.conflict("SLUG_TAKEN", "Đường dẫn này đã được dùng. Hãy nhập đường dẫn khác");
    }
}
