package com.buildpc.content.service;

import java.time.Clock;
import java.util.List;

import com.buildpc.catalog.service.Slugs;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.common.web.PageResponse;
import com.buildpc.content.dto.AdminArticle;
import com.buildpc.content.dto.ArticleRequest;
import com.buildpc.content.dto.ArticleResponse;
import com.buildpc.content.dto.ArticleSummary;
import com.buildpc.content.repository.ArticleStore;
import com.buildpc.content.repository.ArticleStore.Row;
import com.buildpc.image.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Service
@RequiredArgsConstructor
public class ArticleService {

    private final ArticleStore articles;
    private final ImageService images;
    private final PageRefresh pages;
    private final TransactionOperations transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<ArticleSummary> published(int page, int size) {
        return new PageResponse<>(articles.published(page, size).stream().map(ArticleService::summary).toList(), page,
                size, articles.countPublished());
    }

    @Transactional(readOnly = true)
    public ArticleResponse published(String slug) {
        var row = articles.published(slug).orElseThrow(ArticleService::missing);
        return new ArticleResponse(summary(row), row.updatedAt(),
                ArticleHtml.parts(row.content()));
    }

    @Transactional(readOnly = true)
    public PageResponse<AdminArticle> all(int page, int size) {
        return new PageResponse<>(articles.all(page, size).stream().map(ArticleService::view).toList(), page, size,
                articles.count());
    }

    @Transactional(readOnly = true)
    public AdminArticle get(long id) {
        return view(articles.find(id).orElseThrow(ArticleService::missing));
    }

    @Transactional
    public AdminArticle add(ArticleRequest request) {
        try {
            var id = articles.add(cleaned(request), Slugs.choose(null, request.title()), clock.instant());
            pages.afterCommit();
            return get(id);
        } catch (DuplicateKeyException e) {
            throw ContentException.slugTaken();
        }
    }

    @Transactional
    public AdminArticle update(long id, ArticleRequest request) {
        if (!articles.update(id, cleaned(request), clock.instant())) {
            throw missing();
        }
        pages.afterCommit();
        return get(id);
    }

    public void cover(long id, byte[] file) {
        get(id);
        var key = images.save(file);
        try {
            transactions.executeWithoutResult(status -> {
                var row = articles.lock(id).orElseThrow(ArticleService::missing);
                articles.cover(id, key);
                removeCover(row);
                pages.afterCommit();
            });
        } catch (RuntimeException e) {
            images.delete(List.of(key));
            throw e;
        }
    }

    @Transactional
    public void delete(long id) {
        var row = articles.lock(id).orElseThrow(ArticleService::missing);
        articles.delete(id);
        removeCover(row);
        pages.afterCommit();
    }

    private void removeCover(Row row) {
        if (row.coverKey() != null) {
            images.delete(List.of(row.coverKey()));
        }
    }

    private static ArticleRequest cleaned(ArticleRequest request) {
        var html = ArticleHtml.clean(request.content());
        if (!ArticleHtml.hasText(html)) {
            throw ContentException.invalid("CONTENT_EMPTY", "Hãy viết nội dung bài viết");
        }
        return new ArticleRequest(request.title().strip(), request.summary().strip(), html, request.published());
    }

    private static ArticleSummary summary(Row row) {
        return new ArticleSummary(row.title(), row.slug(), row.summary(), coverUrl(row), row.publishedAt());
    }

    private static AdminArticle view(Row row) {
        return new AdminArticle(row.id(), row.title(), row.slug(), row.summary(), row.content(), coverUrl(row),
                row.published(), row.publishedAt(), row.updatedAt());
    }

    private static String coverUrl(Row row) {
        return row.coverKey() == null ? null : ImageService.largeUrl(row.coverKey());
    }

    private static ContentException missing() {
        return ContentException.notFound("bài viết này");
    }
}
