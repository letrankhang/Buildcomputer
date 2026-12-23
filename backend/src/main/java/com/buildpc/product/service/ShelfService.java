package com.buildpc.product.service;

import java.time.Clock;
import java.util.Collection;
import java.util.List;

import com.buildpc.common.web.PageResponse;
import com.buildpc.image.service.ImageService;
import com.buildpc.product.dto.ShelfCount;
import com.buildpc.product.dto.ShelfFilter;
import com.buildpc.product.dto.ShelfItem;
import com.buildpc.product.repository.ShelfQuery;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShelfService {

    private final ShelfQuery shelf;
    private final Clock clock;
    private final FlashPrices flashPrices;

    @Transactional(readOnly = true)
    public PageResponse<ShelfItem> search(ShelfFilter filter, int page, int size) {
        var rows = filter.categoryIds().isEmpty() ? List.<ShelfQuery.Row>of()
                : shelf.search(filter, clock.instant(), flashPrices.current(), page, size);
        var items = rows.stream().map(row -> new ShelfItem(row.id(), row.categoryId(), row.name(), row.slug(),
                row.price(), row.listPrice(), row.imageKey() == null ? null : ImageService.largeUrl(row.imageKey()),
                row.variantIds(), row.specs())).toList();
        return new PageResponse<>(items, page, size, rows.isEmpty() ? 0 : rows.getFirst().total());
    }

    @Transactional(readOnly = true)
    public List<ShelfCount> brands(Collection<Long> categoryIds) {
        return shelf.brands(categoryIds);
    }

    @Transactional(readOnly = true)
    public List<ShelfCount> specs(Collection<Long> categoryIds, Collection<String> codes) {
        return codes.isEmpty() ? List.of() : shelf.specs(categoryIds, codes);
    }
}
