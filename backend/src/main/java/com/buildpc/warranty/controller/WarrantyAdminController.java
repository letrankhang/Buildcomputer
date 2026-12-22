package com.buildpc.warranty.controller;

import java.util.List;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.warranty.dto.AdminWarrantyTicket;
import com.buildpc.warranty.dto.ExchangeRequest;
import com.buildpc.warranty.dto.RefundRequest;
import com.buildpc.warranty.dto.TakeBackRequest;
import com.buildpc.warranty.dto.WarrantyItem;
import com.buildpc.warranty.dto.WarrantyNote;
import com.buildpc.warranty.dto.WarrantyStatus;
import com.buildpc.warranty.dto.WarrantyTicketRequest;
import com.buildpc.warranty.dto.WarrantyTicketResponse;
import com.buildpc.warranty.dto.WarrantyTicketSummary;
import com.buildpc.warranty.service.WarrantyDesk;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class WarrantyAdminController {

    private static final String READ = "hasAuthority('warranty:read')";
    private static final String PROCESS = "hasAuthority('warranty:process')";
    private static final String STOCK = "hasAuthority('stock:write')";

    private final WarrantyDesk desk;

    @GetMapping("/warranty-items")
    @PreAuthorize(READ)
    public List<WarrantyItem> items(@RequestParam @Size(max = 100) String q) {
        return desk.items(q);
    }

    @GetMapping("/warranty-tickets")
    @PreAuthorize(READ)
    public PageResponse<WarrantyTicketSummary> search(@RequestParam(defaultValue = "") @Size(max = 100) String q,
            @RequestParam(required = false) WarrantyStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return desk.search(q, status, page, size);
    }

    @GetMapping("/warranty-tickets/{id}")
    @PreAuthorize(READ)
    public AdminWarrantyTicket one(@PathVariable long id) {
        return desk.get(id);
    }

    @PostMapping("/warranty-tickets")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(PROCESS)
    public WarrantyTicketResponse open(@CurrentUserId Long me, HttpServletRequest http,
            @Valid @RequestBody WarrantyTicketRequest body) {
        return desk.open(new Actor(me, http.getRemoteAddr()), body);
    }

    @PostMapping("/warranty-tickets/{id}/accept")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(PROCESS)
    public void accept(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id) {
        desk.accept(new Actor(me, http.getRemoteAddr()), id);
    }

    @PostMapping("/warranty-tickets/{id}/reject")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(PROCESS)
    public void reject(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody WarrantyNote body) {
        desk.reject(new Actor(me, http.getRemoteAddr()), id, body.note());
    }

    @PostMapping("/warranty-tickets/{id}/logs")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(PROCESS)
    public void log(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody WarrantyNote body) {
        desk.log(new Actor(me, http.getRemoteAddr()), id, body.note());
    }

    @PostMapping("/warranty-tickets/{id}/repaired")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(PROCESS)
    public void repaired(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody WarrantyNote body) {
        desk.repaired(new Actor(me, http.getRemoteAddr()), id, body.note());
    }

    @PostMapping("/warranty-tickets/{id}/exchange")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(STOCK)
    public void exchange(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody ExchangeRequest body) {
        desk.exchange(new Actor(me, http.getRemoteAddr()), id, body);
    }

    @PostMapping("/warranty-tickets/{id}/take-back")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(STOCK)
    public void takeBack(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody TakeBackRequest body) {
        desk.takeBack(new Actor(me, http.getRemoteAddr()), id, body.resellable());
    }

    @PostMapping("/warranty-tickets/{id}/refund")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize(PROCESS)
    public void refund(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody RefundRequest body) {
        desk.refund(new Actor(me, http.getRemoteAddr()), id, body.amount());
    }
}
