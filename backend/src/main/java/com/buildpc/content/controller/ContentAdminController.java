package com.buildpc.content.controller;

import java.io.IOException;
import java.util.List;

import com.buildpc.common.web.PageResponse;
import com.buildpc.content.dto.AdminArticle;
import com.buildpc.content.dto.AdminBanner;
import com.buildpc.content.dto.ArticleRequest;
import com.buildpc.content.dto.BannerRequest;
import com.buildpc.content.service.ArticleService;
import com.buildpc.content.service.BannerService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('content:write')")
public class ContentAdminController {

    private final ArticleService articles;
    private final BannerService banners;

    @GetMapping("/articles")
    public PageResponse<AdminArticle> articles(@RequestParam(defaultValue = "0") @Min(0) @Max(10_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return articles.all(page, size);
    }

    @GetMapping("/articles/{id}")
    public AdminArticle article(@PathVariable long id) {
        return articles.get(id);
    }

    @PostMapping("/articles")
    @ResponseStatus(HttpStatus.CREATED)
    public AdminArticle add(@Valid @RequestBody ArticleRequest body) {
        return articles.add(body);
    }

    @PutMapping("/articles/{id}")
    public AdminArticle update(@PathVariable long id, @Valid @RequestBody ArticleRequest body) {
        return articles.update(id, body);
    }

    @PutMapping(value = "/articles/{id}/cover", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cover(@PathVariable long id, @RequestParam MultipartFile file) throws IOException {
        articles.cover(id, file.getBytes());
    }

    @DeleteMapping("/articles/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteArticle(@PathVariable long id) {
        articles.delete(id);
    }

    @GetMapping("/banners")
    public List<AdminBanner> banners() {
        return banners.all();
    }

    @PostMapping("/banners")
    @ResponseStatus(HttpStatus.CREATED)
    public long add(@Valid @RequestBody BannerRequest body) {
        return banners.add(body);
    }

    @PutMapping("/banners/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void update(@PathVariable long id, @Valid @RequestBody BannerRequest body) {
        banners.update(id, body);
    }

    @PutMapping(value = "/banners/{id}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void image(@PathVariable long id, @RequestParam MultipartFile file) throws IOException {
        banners.image(id, file.getBytes());
    }

    @DeleteMapping("/banners/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteBanner(@PathVariable long id) {
        banners.delete(id);
    }
}
