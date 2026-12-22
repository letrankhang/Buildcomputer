package com.buildpc.builder.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;

import com.buildpc.builder.repository.BuildStore.Item;
import com.buildpc.builder.repository.BuildStore.Template;
import com.buildpc.builder.dto.BuildTemplate;
import com.buildpc.builder.dto.CreateTemplateRequest;
import com.buildpc.builder.dto.Purpose;
import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.builder.dto.TemplateRequest;
import com.buildpc.builder.repository.BuildStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class TemplateService {

    private static final int MAX_SUGGESTIONS = 3;

    private final BuildStore builds;
    private final BuilderService builder;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<BuildTemplate> all() {
        var templates = builds.templates();
        var items = builds.items(templates.stream().map(Template::id).toList());
        return templates.stream().map(template -> toResponse(template, items.getOrDefault(template.id(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<BuildTemplate> suggest(Purpose purpose, long budget) {
        return all().stream().filter(template -> template.active() && template.purpose() == purpose)
                .filter(template -> template.check().purchasable() && template.check().total() <= budget)
                .sorted(Comparator.comparing((BuildTemplate template) -> template.check().total()).reversed())
                .limit(MAX_SUGGESTIONS).toList();
    }

    @Transactional
    public BuildTemplate create(CreateTemplateRequest request) {
        var check = builder.check(request.items());
        if (!check.missingSlots().isEmpty()
                || check.results().stream().anyMatch(result -> result.level() == RuleLevel.ERROR
                        && !BuilderService.STOCK_RULE.equals(result.rule()))) {
            throw BuilderException.conflict("BUILD_NOT_READY", "Cấu hình mẫu phải đủ linh kiện và tương thích");
        }
        var id = builds.create(null, request.name().strip(), clock.instant());
        builds.replaceItems(id, check.items());
        builds.addTemplate(id, request.purpose());
        return get(id);
    }

    @Transactional
    public BuildTemplate update(long id, TemplateRequest request) {
        get(id);
        builds.rename(id, request.name().strip(), clock.instant());
        builds.changeTemplate(id, request.purpose(), request.active());
        return get(id);
    }

    @Transactional
    public void delete(long id) {
        get(id);
        builds.delete(id);
    }

    private BuildTemplate get(long id) {
        return toResponse(builds.template(id).orElseThrow(BuilderException::notFound),
                builds.items(List.of(id)).getOrDefault(id, List.of()));
    }

    private BuildTemplate toResponse(Template template, List<Item> items) {
        return new BuildTemplate(template.id(), template.name(), template.purpose(), template.active(),
                builder.recheck(items));
    }
}
