package com.buildpc.builder.controller;

import java.util.List;

import com.buildpc.builder.dto.BundleRequest;
import com.buildpc.builder.dto.BundleResponse;
import com.buildpc.builder.service.BundleAdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('product:write')")
public class BundleController {

    private final BundleAdminService bundles;

    @GetMapping("/bundles")
    public List<BundleResponse> all() {
        return bundles.all();
    }

    @PostMapping("/build-templates/{id}/bundle")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void define(@PathVariable long id, @Valid @RequestBody BundleRequest body) {
        bundles.define(id, body.sku());
    }

    @DeleteMapping("/bundles/{variantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void dissolve(@PathVariable long variantId) {
        bundles.dissolve(variantId);
    }
}
