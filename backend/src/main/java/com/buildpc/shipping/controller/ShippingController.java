package com.buildpc.shipping.controller;

import com.buildpc.common.address.Province;
import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.shipping.dto.ShippingQuote;
import com.buildpc.shipping.dto.ShippingRates;
import com.buildpc.shipping.service.ShippingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingService shipping;

    @GetMapping("/shipping/quote")
    public ShippingQuote quote(@RequestParam Province province) {
        return shipping.quote(province);
    }

    @GetMapping("/admin/shipping-rates")
    @PreAuthorize("hasAuthority('shipping:write')")
    public ShippingRates all() {
        return shipping.all();
    }

    @PutMapping("/admin/shipping-rates")
    @PreAuthorize("hasAuthority('shipping:write')")
    public ShippingRates replace(@CurrentUserId Long me, @Valid @RequestBody ShippingRates body,
            HttpServletRequest http) {
        return shipping.replace(new Actor(me, http.getRemoteAddr()), body);
    }
}
