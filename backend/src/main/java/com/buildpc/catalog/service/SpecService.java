package com.buildpc.catalog.service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import com.buildpc.catalog.dto.CreateSpecRequest;
import com.buildpc.catalog.dto.SpecKind;
import com.buildpc.catalog.dto.SpecRequest;
import com.buildpc.catalog.dto.SpecResponse;
import com.buildpc.catalog.entity.Category;
import com.buildpc.catalog.entity.SpecDefinition;
import com.buildpc.catalog.repository.CategoryRepository;
import com.buildpc.catalog.repository.SpecDefinitionRepository;
import com.buildpc.common.exception.FieldErrorItem;
import com.buildpc.common.pages.PageRefresh;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SpecService {

    private static final int MAX_TEXT = 500;
    private static final BigDecimal MAX_NUMBER = new BigDecimal("1000000000");

    private final SpecDefinitionRepository specs;
    private final CategoryRepository categories;
    private final PageRefresh pages;

    @Transactional(readOnly = true)
    public List<SpecResponse> ofCategory(long categoryId) {
        return definitions(categoryId).stream().map(SpecService::toResponse).toList();
    }

    @Transactional
    public SpecResponse create(CreateSpecRequest request) {
        var family = family(categories.lockAll(), request.categoryId());
        if (specs.findByCategoryIdInOrderByPositionAscIdAsc(family).stream()
                .anyMatch(other -> other.getCode().equals(request.code()))) {
            throw CatalogException.conflict("SPEC_CODE_TAKEN", "Danh mục cha hoặc con đã có thông số mang mã này");
        }
        var spec = new SpecDefinition();
        spec.setCategoryId(request.categoryId());
        spec.setCode(request.code());
        spec.setType(request.type());
        apply(request.details(), spec);
        pages.afterCommit();
        return toResponse(specs.save(spec));
    }

    @Transactional
    public SpecResponse update(long id, SpecRequest request) {
        categories.lockAll();
        var spec = find(id);
        apply(request, spec);
        if (spec.getType().hasOptions() && specs.findByCategoryIdInOrderByPositionAscIdAsc(
                List.of(spec.getCategoryId())).stream()
                .anyMatch(other -> spec.getCode().equals(other.getRequiredIfCode())
                        && !spec.getOptions().contains(other.getRequiredIfValue()))) {
            throw builtIn();
        }
        if (spec.getOptionGroup() != null) {
            specs.findByOptionGroup(spec.getOptionGroup()).forEach(other -> other.setOptions(spec.getOptions()));
        }
        pages.afterCommit();
        return toResponse(spec);
    }

    @Transactional
    public void delete(long id) {
        var spec = find(id);
        if (spec.isBuilder()) {
            throw builtIn();
        }
        specs.delete(spec);
        pages.afterCommit();
    }

    @Transactional(readOnly = true)
    public List<FieldErrorItem> check(long categoryId, Map<String, Object> values) {
        var definitions = definitions(categoryId);
        var errors = new ArrayList<FieldErrorItem>();
        var unknown = new HashSet<>(values.keySet());
        for (var spec : definitions) {
            unknown.remove(spec.getCode());
            var value = values.get(spec.getCode());
            var message = isEmpty(value) ? (isNeeded(spec, values) ? "Hãy nhập " + spec.getLabel() : null)
                    : problem(spec, value);
            if (message != null) {
                errors.add(new FieldErrorItem(spec.getCode(), message));
            }
        }
        unknown.stream().sorted().forEach(code ->
                errors.add(new FieldErrorItem(code, "Danh mục này không có thông số đó")));
        return errors;
    }

    private static boolean isNeeded(SpecDefinition spec, Map<String, Object> values) {
        return spec.isRequired() || spec.getRequiredIfCode() != null
                && spec.getRequiredIfValue().equals(String.valueOf(values.get(spec.getRequiredIfCode())));
    }

    private static boolean isEmpty(Object value) {
        return value == null || value instanceof String text && text.isBlank()
                || value instanceof Collection<?> list && list.isEmpty();
    }

    private static String problem(SpecDefinition spec, Object value) {
        return switch (spec.getType()) {
            case NUMBER -> value instanceof Number number && inRange(number) ? null
                    : "Phải là số từ 0 đến 1 tỷ";
            case BOOLEAN -> value instanceof Boolean ? null : "Phải là có hoặc không";
            case CHOICE -> spec.getOptions().contains(value) ? null : "Hãy chọn một giá trị trong danh sách";
            case MULTI_CHOICE -> value instanceof Collection<?> list && spec.getOptions().containsAll(list)
                    && new HashSet<>(list).size() == list.size() ? null
                    : "Chỉ chọn các giá trị trong danh sách, mỗi giá trị một lần";
            case TEXT -> value instanceof String text && text.length() <= MAX_TEXT
                    && text.chars().noneMatch(Character::isISOControl) ? null
                    : "Phải là một dòng chữ dài tối đa " + MAX_TEXT + " ký tự";
        };
    }

    private static boolean inRange(Number number) {
        if (number instanceof Double value && !Double.isFinite(value)) {
            return false;
        }
        var exact = new BigDecimal(number.toString());
        return exact.signum() >= 0 && exact.compareTo(MAX_NUMBER) <= 0;
    }

    private List<SpecDefinition> definitions(long categoryId) {
        var category = categories.findById(categoryId)
                .orElseThrow(() -> CatalogException.notFound("danh mục này"));
        var line = Stream.of(category.getParentId(), categoryId).filter(Objects::nonNull).toList();
        return specs.findByCategoryIdInOrderByPositionAscIdAsc(line);
    }

    private static List<Long> family(List<Category> all, long id) {
        var category = all.stream().filter(other -> other.getId() == id).findFirst()
                .orElseThrow(() -> CatalogException.notFound("danh mục này"));
        return all.stream()
                .filter(other -> other.getId() == id || Objects.equals(other.getParentId(), id)
                        || other.getId().equals(category.getParentId()))
                .map(Category::getId)
                .toList();
    }

    private static void apply(SpecRequest request, SpecDefinition spec) {
        var options = request.options().stream().map(String::strip).distinct().toList();
        if (spec.getType().hasOptions() == options.isEmpty()) {
            throw CatalogException.invalid("SPEC_OPTIONS",
                    "Kiểu chọn cần ít nhất một giá trị, các kiểu khác không có danh sách giá trị");
        }
        if (request.filterable() && spec.getType() == SpecKind.TEXT) {
            throw CatalogException.invalid("SPEC_NOT_FILTERABLE", "Thông số dạng chữ tự do không dùng để lọc được");
        }
        if (spec.isBuilder() && !request.required() && spec.getRequiredIfCode() == null) {
            throw builtIn();
        }
        spec.setLabel(request.label().strip());
        spec.setUnit(request.unit() == null || request.unit().isBlank() ? null : request.unit().strip());
        spec.setOptions(options);
        spec.setRequired(request.required());
        spec.setFilterable(request.filterable());
        spec.setPosition(request.position());
    }

    private SpecDefinition find(long id) {
        return specs.findById(id).orElseThrow(() -> CatalogException.notFound("thông số này"));
    }

    private static CatalogException builtIn() {
        return CatalogException.conflict("SPEC_BUILT_IN",
                "PC Builder cần thông số này nên không xóa, bỏ bắt buộc hoặc bỏ giá trị đó được");
    }

    private static SpecResponse toResponse(SpecDefinition spec) {
        return new SpecResponse(spec.getId(), spec.getCategoryId(), spec.getCode(), spec.getLabel(), spec.getType(),
                spec.getUnit(), spec.getOptions(), spec.getOptionGroup() != null, spec.isRequired(),
                spec.getRequiredIfCode(), spec.getRequiredIfValue(), spec.isFilterable(), spec.isBuilder(), spec.getPosition());
    }
}
