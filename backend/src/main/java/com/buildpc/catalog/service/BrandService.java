package com.buildpc.catalog.service;

import java.util.List;

import com.buildpc.catalog.dto.BrandRequest;
import com.buildpc.catalog.dto.BrandResponse;
import com.buildpc.catalog.entity.Brand;
import com.buildpc.catalog.repository.BrandRepository;
import com.buildpc.common.pages.PageRefresh;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class BrandService {

    private final BrandRepository brands;
    private final PageRefresh pages;
    private final ApplicationEventPublisher events;

    @Transactional(readOnly = true)
    public List<BrandResponse> visible() {
        return all().stream().filter(BrandResponse::active).toList();
    }

    @Transactional(readOnly = true)
    public List<BrandResponse> all() {
        return brands.findAll(Sort.by("name")).stream().map(BrandService::toResponse).toList();
    }

    @Transactional
    public BrandResponse create(BrandRequest request) {
        return save(new Brand(), request);
    }

    @Transactional
    public BrandResponse update(long id, BrandRequest request) {
        return save(find(id), request);
    }

    @Transactional
    public void delete(long id) {
        brands.delete(find(id));
        try {
            brands.flush();
            pages.afterCommit();
        } catch (DataIntegrityViolationException e) {
            throw CatalogException.conflict("BRAND_IN_USE", "Thương hiệu còn sản phẩm. Hãy ẩn thay vì xóa");
        }
    }

    private BrandResponse save(Brand brand, BrandRequest request) {
        var slug = Slugs.choose(request.slug(), request.name());
        if (brands.existsBySlugAndIdNot(slug, brand.getId() == null ? 0 : brand.getId())) {
            throw CatalogException.slugTaken();
        }
        var renamed = brand.getId() != null && !request.name().strip().equals(brand.getName());
        brand.setName(request.name().strip());
        brand.setSlug(slug);
        brand.setActive(request.active());
        try {
            brands.saveAndFlush(brand);
        } catch (DataIntegrityViolationException e) {
            throw CatalogException.slugTaken();
        }
        if (renamed) {
            events.publishEvent(new BrandRenamed(brand.getId()));
        }
        pages.afterCommit();
        return toResponse(brand);
    }

    private Brand find(long id) {
        return brands.findById(id).orElseThrow(() -> CatalogException.notFound("thương hiệu này"));
    }

    private static BrandResponse toResponse(Brand brand) {
        return new BrandResponse(brand.getId(), brand.getName(), brand.getSlug(), brand.isActive());
    }
}
