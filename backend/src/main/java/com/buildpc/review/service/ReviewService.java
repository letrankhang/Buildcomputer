package com.buildpc.review.service;

import java.time.Clock;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.common.web.PageResponse;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.service.OrderCompleted;
import com.buildpc.product.service.ProductService;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.review.dto.Rating;
import com.buildpc.review.dto.ReviewRequest;
import com.buildpc.review.dto.ReviewResponse;
import com.buildpc.review.dto.ReviewableItem;
import com.buildpc.review.repository.ReviewStore;
import com.buildpc.review.repository.ReviewStore.Item;
import com.buildpc.review.repository.ReviewStore.Row;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewStore reviews;
    private final VariantCatalog catalog;
    private final ProductService products;
    private final ActorDirectory accounts;
    private final Clock clock;

    // Why: the right to review is saved together with the order, or the customer would never get it.
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void allow(OrderCompleted order) {
        catalog.offers(order.lines().stream().map(OrderLine::variantId).toList()).values().forEach(offer ->
                reviews.allow(order.code(), order.userId(), offer.variantId(), offer.productId()));
    }

    @Transactional(readOnly = true)
    public List<ReviewableItem> waiting(long userId, String orderCode) {
        var items = reviews.waiting(userId, orderCode);
        var offers = catalog.offers(items.stream().map(Item::variantId).toList());
        return items.stream().map(item -> new ReviewableItem(item.id(), offers.get(item.variantId()).name(),
                offers.get(item.variantId()).imageUrl())).toList();
    }

    @Transactional
    public void write(long userId, ReviewRequest request) {
        var item = reviews.item(request.itemId(), userId).orElseThrow(() ->
                ReviewException.notFound("sản phẩm bạn đã mua để đánh giá"));
        if (!reviews.add(item, shortName(accounts.name(userId)), request.rating(), request.content().strip(),
                clock.instant())) {
            throw ReviewException.repeated();
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<ReviewResponse> ofProduct(String slug, int page, int size) {
        var product = products.findVisible(slug).orElseThrow(() -> ReviewException.notFound("sản phẩm này"));
        return new PageResponse<>(reviews.approved(product.id(), page, size).stream().map(Row::review).toList(), page,
                size, rating(product.id()).count().longValue());
    }

    @Transactional(readOnly = true)
    public Rating rating(long productId) {
        return reviews.rating(productId);
    }

    // Why: reviews are public, so they show enough to tell people apart and no more.
    static String shortName(String fullName) {
        var words = fullName.strip().split("\\s+");
        return Stream.concat(Arrays.stream(words).limit(words.length - 1L).map(word ->
                word.substring(0, word.offsetByCodePoints(0, 1)) + "."), Stream.of(words[words.length - 1]))
                .collect(Collectors.joining(" "));
    }
}
