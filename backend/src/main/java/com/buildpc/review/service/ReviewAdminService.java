package com.buildpc.review.service;

import java.time.Clock;
import java.util.Map;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.pages.PageRefresh;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.review.dto.AdminReview;
import com.buildpc.review.dto.ReviewStatus;
import com.buildpc.review.repository.ReviewStore;
import com.buildpc.review.repository.ReviewStore.Row;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewAdminService {

    private final ReviewStore reviews;
    private final VariantCatalog catalog;
    private final AuditService audit;
    private final PageRefresh pages;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<AdminReview> search(ReviewStatus status, int page, int size) {
        var rows = reviews.withStatus(status, page, size);
        var offers = catalog.offers(rows.stream().map(Row::variantId).toList());
        return new PageResponse<>(rows.stream().map(row -> new AdminReview(row.review(), row.status(),
                offers.get(row.variantId()).name(), offers.get(row.variantId()).slug(), row.orderCode())).toList(), page,
                size, reviews.count(status));
    }

    @Transactional
    public void moderate(Actor actor, long id, ReviewStatus status) {
        var row = reviews.lock(id).orElseThrow(() -> ReviewException.notFound("đánh giá này"));
        if (row.status() != status) {
            reviews.setStatus(id, status);
            save(actor, "REVIEW_MODERATED", row, Map.of("status", row.status()), Map.of("status", status));
        }
    }

    @Transactional
    public void reply(Actor actor, long id, String reply) {
        var row = reviews.lock(id).orElseThrow(() -> ReviewException.notFound("đánh giá này"));
        reviews.setReply(id, reply.strip(), clock.instant());
        save(actor, "REVIEW_REPLIED", row, row.review().reply() == null ? null : Map.of("reply", row.review().reply()),
                Map.of("reply", reply.strip()));
    }

    private void save(Actor actor, String action, Row row, Object before, Object after) {
        audit.record(actor, action, new AuditTarget("REVIEW", row.review().id(), row.orderCode()), before, after);
        pages.afterCommit();
    }
}
