package com.buildpc.promotion.controller;

import java.util.List;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.promotion.dto.ComboRequest;
import com.buildpc.promotion.dto.ComboResponse;
import com.buildpc.promotion.dto.CouponRequest;
import com.buildpc.promotion.dto.CouponResponse;
import com.buildpc.promotion.dto.FlashSaleRequest;
import com.buildpc.promotion.dto.FlashSaleResponse;
import com.buildpc.promotion.service.ComboService;
import com.buildpc.promotion.service.CouponService;
import com.buildpc.promotion.service.FlashSaleService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('promotion:write')")
public class PromotionAdminController {

    private final CouponService coupons;
    private final FlashSaleService flashSales;
    private final ComboService combos;

    @GetMapping("/coupons")
    public List<CouponResponse> coupons() {
        return coupons.all();
    }

    @PostMapping("/coupons")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addCoupon(@CurrentUserId Long me, HttpServletRequest http,
            @Valid @RequestBody CouponRequest body) {
        coupons.save(new Actor(me, http.getRemoteAddr()), null, body);
    }

    @PutMapping("/coupons/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeCoupon(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable long id, @Valid @RequestBody CouponRequest body) {
        coupons.save(new Actor(me, http.getRemoteAddr()), id, body);
    }

    @GetMapping("/flash-sales")
    public List<FlashSaleResponse> flashSales() {
        return flashSales.all();
    }

    @PostMapping("/flash-sales")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addFlashSale(@CurrentUserId Long me, HttpServletRequest http,
            @Valid @RequestBody FlashSaleRequest body) {
        flashSales.save(new Actor(me, http.getRemoteAddr()), null, body);
    }

    @PutMapping("/flash-sales/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeFlashSale(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable long id, @Valid @RequestBody FlashSaleRequest body) {
        flashSales.save(new Actor(me, http.getRemoteAddr()), id, body);
    }

    @GetMapping("/combos")
    public List<ComboResponse> combos() {
        return combos.all();
    }

    @PostMapping("/combos")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addCombo(@CurrentUserId Long me, HttpServletRequest http,
            @Valid @RequestBody ComboRequest body) {
        combos.save(new Actor(me, http.getRemoteAddr()), null, body);
    }

    @PutMapping("/combos/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeCombo(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable long id, @Valid @RequestBody ComboRequest body) {
        combos.save(new Actor(me, http.getRemoteAddr()), id, body);
    }
}
