package com.buildpc.content.controller;

import java.util.List;

import com.buildpc.common.web.PageResponse;
import com.buildpc.content.dto.ArticleResponse;
import com.buildpc.content.dto.ArticleSummary;
import com.buildpc.content.dto.Banner;
import com.buildpc.content.service.ArticleService;
import com.buildpc.content.service.BannerService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ContentController {

    private final ArticleService articles;
    private final BannerService banners;

    @GetMapping("/articles")
    public PageResponse<ArticleSummary> articles(@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size) {
        return articles.published(page, size);
    }

    @GetMapping("/articles/{slug}")
    public ArticleResponse article(@PathVariable String slug) {
        return articles.published(slug);
    }

    @GetMapping("/banners")
    public List<Banner> banners() {
        return banners.visible();
    }
}
