package com.buildpc.setting.controller;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.setting.dto.ShopInfo;
import com.buildpc.setting.dto.StoreSettings;
import com.buildpc.setting.service.StoreSettingService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class SettingController {

    private final StoreSettingService settings;

    @GetMapping("/shop-info")
    public ShopInfo info() {
        return settings.info();
    }

    @GetMapping("/admin/settings")
    @PreAuthorize("hasAuthority('settings:write')")
    public StoreSettings get() {
        return settings.get();
    }

    @PutMapping("/admin/settings")
    @PreAuthorize("hasAuthority('settings:write')")
    public StoreSettings save(@CurrentUserId Long me, HttpServletRequest http,
            @Valid @RequestBody StoreSettings body) {
        return settings.save(new Actor(me, http.getRemoteAddr()), body);
    }
}
