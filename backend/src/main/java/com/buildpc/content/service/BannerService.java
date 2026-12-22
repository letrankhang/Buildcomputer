package com.buildpc.content.service;

import java.time.Clock;
import java.util.List;

import com.buildpc.common.pages.PageRefresh;
import com.buildpc.content.dto.AdminBanner;
import com.buildpc.content.dto.Banner;
import com.buildpc.content.dto.BannerRequest;
import com.buildpc.content.repository.BannerStore;
import com.buildpc.content.repository.BannerStore.Row;
import com.buildpc.image.service.ImageService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Service
@RequiredArgsConstructor
public class BannerService {

    private static final int MAX_VISIBLE = 5;

    private final BannerStore banners;
    private final ImageService images;
    private final PageRefresh pages;
    private final TransactionOperations transactions;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<Banner> visible() {
        return banners.visible(clock.instant(), MAX_VISIBLE).stream().map(banner ->
                new Banner(banner.id(), banner.title(), banner.link(), imageUrl(banner))).toList();
    }

    @Transactional(readOnly = true)
    public List<AdminBanner> all() {
        return banners.all().stream().map(banner -> new AdminBanner(banner.id(), banner.title(), banner.link(),
                imageUrl(banner), banner.position(), banner.active(), banner.startsAt(), banner.endsAt())).toList();
    }

    @Transactional
    public long add(BannerRequest request) {
        checkTimes(request);
        pages.afterCommit();
        return banners.add(request);
    }

    @Transactional
    public void update(long id, BannerRequest request) {
        checkTimes(request);
        if (!banners.update(id, request)) {
            throw missing();
        }
        pages.afterCommit();
    }

    public void image(long id, byte[] file) {
        var key = images.save(file);
        try {
            transactions.executeWithoutResult(status -> {
                var row = banners.lock(id).orElseThrow(BannerService::missing);
                banners.image(id, key);
                removeImage(row);
                pages.afterCommit();
            });
        } catch (RuntimeException e) {
            images.delete(List.of(key));
            throw e;
        }
    }

    @Transactional
    public void delete(long id) {
        var row = banners.lock(id).orElseThrow(BannerService::missing);
        banners.delete(id);
        removeImage(row);
        pages.afterCommit();
    }

    private void removeImage(Row row) {
        if (row.imageKey() != null) {
            images.delete(List.of(row.imageKey()));
        }
    }

    private static String imageUrl(Row row) {
        return row.imageKey() == null ? null : ImageService.largeUrl(row.imageKey());
    }

    private static void checkTimes(BannerRequest request) {
        if (request.startsAt() != null && request.endsAt() != null && !request.endsAt().isAfter(request.startsAt())) {
            throw ContentException.invalid("WRONG_TIMES", "Thời gian kết thúc phải sau thời gian bắt đầu");
        }
    }

    private static ContentException missing() {
        return ContentException.notFound("banner này");
    }
}
