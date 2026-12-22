package com.buildpc.review.controller;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.review.dto.AdminReview;
import com.buildpc.review.dto.ReplyRequest;
import com.buildpc.review.dto.ReviewStatus;
import com.buildpc.review.dto.ReviewStatusRequest;
import com.buildpc.review.service.ReviewAdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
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
@RequestMapping("/api/v1/admin/reviews")
@RequiredArgsConstructor
public class ReviewAdminController {

    private final ReviewAdminService reviews;

    @GetMapping
    @PreAuthorize("hasAuthority('review:moderate')")
    public PageResponse<AdminReview> search(@RequestParam(defaultValue = "PENDING") ReviewStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return reviews.search(status, page, size);
    }

    @PutMapping("/{id}/status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('review:moderate')")
    public void moderate(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody ReviewStatusRequest body) {
        reviews.moderate(new Actor(me, http.getRemoteAddr()), id, body.status());
    }

    @PostMapping("/{id}/reply")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('review:reply')")
    public void reply(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody ReplyRequest body) {
        reviews.reply(new Actor(me, http.getRemoteAddr()), id, body.reply());
    }
}
