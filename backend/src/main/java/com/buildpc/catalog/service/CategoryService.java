package com.buildpc.catalog.service;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import com.buildpc.catalog.dto.CategoryNode;
import com.buildpc.catalog.dto.CategoryRequest;
import com.buildpc.catalog.dto.CategoryResponse;
import com.buildpc.catalog.entity.Category;
import com.buildpc.catalog.repository.CategoryRepository;
import com.buildpc.catalog.repository.SpecDefinitionRepository;
import com.buildpc.common.pages.PageRefresh;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private static final Sort ORDER = Sort.by("position", "id");

    private final CategoryRepository categories;
    private final SpecDefinitionRepository specs;
    private final PageRefresh pages;

    @Transactional(readOnly = true)
    public List<CategoryNode> tree() {
        var visible = categories.findAll(ORDER).stream().filter(Category::isActive).toList();
        var children = visible.stream()
                .filter(category -> category.getParentId() != null)
                .collect(Collectors.groupingBy(Category::getParentId,
                        Collectors.mapping(category -> node(category, List.of()), Collectors.toList())));
        return visible.stream()
                .filter(category -> category.getParentId() == null)
                .map(category -> node(category, children.getOrDefault(category.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> all() {
        return categories.findAll(ORDER).stream().map(CategoryService::toResponse).toList();
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        return save(new Category(), request, categories.lockAll());
    }

    @Transactional
    public CategoryResponse update(long id, CategoryRequest request) {
        var all = categories.lockAll();
        return save(find(all, id), request, all);
    }

    @Transactional
    public void delete(long id) {
        var category = find(categories.lockAll(), id);
        if (category.getBuilderSlot() != null) {
            throw CatalogException.conflict("CATEGORY_BUILT_IN", "PC Builder cần danh mục này nên không xóa được");
        }
        if (categories.existsByParentId(id) || specs.existsByCategoryId(id)) {
            throw inUse();
        }
        categories.delete(category);
        try {
            categories.flush();
            pages.afterCommit();
        } catch (DataIntegrityViolationException e) {
            throw inUse();
        }
    }

    // Why: callers lock all categories, or two moves at once could build a circle.
    private CategoryResponse save(Category category, CategoryRequest request, List<Category> all) {
        var parentId = request.parentId();
        if (parentId != null) {
            var parent = find(all, parentId);
            var hasChildren = all.stream().anyMatch(other -> category.getId() != null
                    && category.getId().equals(other.getParentId()));
            if (parent.getParentId() != null || parentId.equals(category.getId()) || hasChildren) {
                throw CatalogException.invalid("CATEGORY_TOO_DEEP", "Cây danh mục chỉ có hai cấp");
            }
        }
        if (category.getId() != null && specs.existsByCategoryId(category.getId())
                && !Objects.equals(parentId, category.getParentId())) {
            throw CatalogException.conflict("CATEGORY_HAS_SPECS",
                    "Danh mục này có bộ thông số riêng nên không chuyển sang nhánh khác được");
        }
        var slug = Slugs.choose(request.slug(), request.name());
        if (categories.existsBySlugAndIdNot(slug, category.getId() == null ? 0 : category.getId())) {
            throw CatalogException.slugTaken();
        }
        category.setParentId(parentId);
        category.setName(request.name().strip());
        category.setSlug(slug);
        category.setPosition(request.position());
        category.setActive(request.active());
        pages.afterCommit();
        return toResponse(categories.save(category));
    }

    private static Category find(List<Category> all, long id) {
        return all.stream().filter(category -> category.getId() == id).findFirst()
                .orElseThrow(() -> CatalogException.notFound("danh mục này"));
    }

    private static CatalogException inUse() {
        return CatalogException.conflict("CATEGORY_IN_USE",
                "Danh mục còn danh mục con, thông số hoặc sản phẩm. Hãy ẩn danh mục thay vì xóa");
    }

    private static CategoryNode node(Category category, List<CategoryNode> children) {
        return new CategoryNode(category.getId(), category.getName(), category.getSlug(), children);
    }

    private static CategoryResponse toResponse(Category category) {
        return new CategoryResponse(category.getId(), category.getParentId(), category.getName(), category.getSlug(),
                category.getPosition(), category.isActive(), category.getBuilderSlot());
    }
}
