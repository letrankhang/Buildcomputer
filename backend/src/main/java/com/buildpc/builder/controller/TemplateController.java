package com.buildpc.builder.controller;

import java.util.List;

import com.buildpc.builder.dto.BuildTemplate;
import com.buildpc.builder.dto.CreateTemplateRequest;
import com.buildpc.builder.dto.Purpose;
import com.buildpc.builder.dto.TemplateRequest;
import com.buildpc.builder.service.TemplateService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templates;

    @GetMapping("/builder/suggestions")
    public List<BuildTemplate> suggest(@RequestParam Purpose purpose,
            @RequestParam @Min(1) @Max(1_000_000_000) long budget) {
        return templates.suggest(purpose, budget);
    }

    @GetMapping("/admin/build-templates")
    @PreAuthorize("hasAuthority('product:write')")
    public List<BuildTemplate> all() {
        return templates.all();
    }

    @PostMapping("/admin/build-templates")
    @PreAuthorize("hasAuthority('product:write')")
    @ResponseStatus(HttpStatus.CREATED)
    public BuildTemplate create(@Valid @RequestBody CreateTemplateRequest body) {
        return templates.create(body);
    }

    @PutMapping("/admin/build-templates/{id}")
    @PreAuthorize("hasAuthority('product:write')")
    public BuildTemplate update(@PathVariable long id, @Valid @RequestBody TemplateRequest body) {
        return templates.update(id, body);
    }

    @DeleteMapping("/admin/build-templates/{id}")
    @PreAuthorize("hasAuthority('product:write')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        templates.delete(id);
    }
}
