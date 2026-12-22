package com.buildpc.builder.controller;

import com.buildpc.builder.dto.BuildCheck;
import com.buildpc.builder.dto.BuyBuildRequest;
import com.buildpc.builder.dto.SaveBuildRequest;
import com.buildpc.builder.dto.SavedBuild;
import com.buildpc.builder.dto.ShareLink;
import com.buildpc.builder.service.SavedBuildService;
import com.buildpc.cart.dto.CartResponse;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/builds")
@RequiredArgsConstructor
public class SavedBuildController {

    private final SavedBuildService builds;

    @GetMapping
    public PageResponse<SavedBuild> list(@CurrentUserId Long me,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1000) int page,
            @RequestParam(defaultValue = "10") @Min(1) @Max(20) int size) {
        return builds.ofUser(me, page, size);
    }

    @GetMapping("/{id}")
    public SavedBuild get(@CurrentUserId Long me, @PathVariable long id) {
        return builds.get(me, id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SavedBuild create(@CurrentUserId Long me, @Valid @RequestBody SaveBuildRequest body) {
        return builds.create(me, body);
    }

    @PutMapping("/{id}")
    public SavedBuild update(@CurrentUserId Long me, @PathVariable long id,
            @Valid @RequestBody SaveBuildRequest body) {
        return builds.update(me, id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@CurrentUserId Long me, @PathVariable long id) {
        builds.delete(me, id);
    }

    @PostMapping("/{id}/share")
    public ShareLink share(@CurrentUserId Long me, @PathVariable long id) {
        return builds.share(me, id);
    }

    @DeleteMapping("/{id}/share")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void stopSharing(@CurrentUserId Long me, @PathVariable long id) {
        builds.stopSharing(me, id);
    }

    @GetMapping("/shared/{code}")
    public BuildCheck shared(@PathVariable @Size(max = 16) String code) {
        return builds.shared(code);
    }

    @PostMapping("/{id}/add-to-cart")
    public CartResponse addToCart(@CurrentUserId Long me, @PathVariable long id,
            @Valid @RequestBody BuyBuildRequest body) {
        return builds.addToCart(me, id, body.acceptWarnings(), body.assemble());
    }
}
