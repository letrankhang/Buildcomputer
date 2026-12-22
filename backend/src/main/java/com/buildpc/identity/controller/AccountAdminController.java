package com.buildpc.identity.controller;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.identity.dto.AccessOptions;
import com.buildpc.identity.dto.AccountResponse;
import com.buildpc.identity.dto.AccountSummary;
import com.buildpc.identity.dto.CreateStaffRequest;
import com.buildpc.identity.dto.ExtraPermissionsRequest;
import com.buildpc.identity.dto.LockRequest;
import com.buildpc.identity.dto.UpdateAccountRequest;
import com.buildpc.identity.service.AccountAdminService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@PreAuthorize("hasAuthority('user:manage')")
@RequiredArgsConstructor
public class AccountAdminController {

    private final AccountAdminService accounts;

    @GetMapping("/users")
    public PageResponse<AccountSummary> search(
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(defaultValue = "") @Pattern(regexp = "[A-Z_]{0,32}") String role,
            @RequestParam(required = false) Boolean locked,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return accounts.search(q, role, locked, page, size);
    }

    @GetMapping("/access-options")
    public AccessOptions options() {
        return accounts.options();
    }

    @GetMapping("/users/{id}")
    public AccountResponse get(@PathVariable long id) {
        return accounts.get(id);
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public AccountResponse create(@CurrentUserId Long me, HttpServletRequest http,
            @Valid @RequestBody CreateStaffRequest body) {
        return accounts.createStaff(new Actor(me, http.getRemoteAddr()), body);
    }

    @PatchMapping("/users/{id}")
    public AccountResponse update(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody UpdateAccountRequest body) {
        return accounts.update(new Actor(me, http.getRemoteAddr()), id, body);
    }

    @PutMapping("/users/{id}/lock")
    public AccountResponse lock(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody LockRequest body) {
        return accounts.setLocked(new Actor(me, http.getRemoteAddr()), id, body.locked());
    }

    @PutMapping("/users/{id}/permissions")
    public AccountResponse permissions(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody ExtraPermissionsRequest body) {
        return accounts.setExtraPermissions(new Actor(me, http.getRemoteAddr()), id, body);
    }
}
