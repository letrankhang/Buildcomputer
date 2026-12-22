package com.buildpc.shop.service;

import java.time.Clock;
import java.util.List;

import com.buildpc.shop.dto.ProductCard;
import com.buildpc.shop.repository.WishlistStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WishlistService {

    private static final int MAX = 100;

    private final WishlistStore wishes;
    private final ShopService shop;
    private final Clock clock;

    @Transactional(readOnly = true)
    public List<ProductCard> of(long userId) {
        return shop.cards(wishes.of(userId));
    }

    @Transactional
    public List<ProductCard> add(long userId, long productId) {
        if (shop.cards(List.of(productId)).isEmpty()) {
            throw ShopException.notFound("sản phẩm này");
        }
        var wished = wishes.of(userId);
        if (wished.size() >= MAX && !wished.contains(productId)) {
            throw ShopException.conflict("WISHLIST_FULL", "Danh sách yêu thích chỉ chứa được " + MAX + " sản phẩm");
        }
        wishes.add(userId, productId, clock.instant());
        return of(userId);
    }

    @Transactional
    public List<ProductCard> remove(long userId, long productId) {
        wishes.remove(userId, productId);
        return of(userId);
    }
}
