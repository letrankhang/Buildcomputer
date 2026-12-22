package com.buildpc.shop.controller;

import java.util.List;

import com.buildpc.common.security.CurrentUserId;
import com.buildpc.shop.dto.ProductCard;
import com.buildpc.shop.service.WishlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/wishlist")
@RequiredArgsConstructor
public class WishlistController {

    private final WishlistService wishlist;

    @GetMapping
    public List<ProductCard> mine(@CurrentUserId Long me) {
        return wishlist.of(me);
    }

    @PutMapping("/{productId}")
    public List<ProductCard> add(@CurrentUserId Long me, @PathVariable long productId) {
        return wishlist.add(me, productId);
    }

    @DeleteMapping("/{productId}")
    public List<ProductCard> remove(@CurrentUserId Long me, @PathVariable long productId) {
        return wishlist.remove(me, productId);
    }
}
