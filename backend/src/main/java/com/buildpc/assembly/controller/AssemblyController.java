package com.buildpc.assembly.controller;

import com.buildpc.assembly.dto.AssemblyStatus;
import com.buildpc.assembly.dto.IssueRequest;
import com.buildpc.assembly.dto.ReplaceRequest;
import com.buildpc.assembly.dto.ResultRequest;
import com.buildpc.assembly.dto.TicketResponse;
import com.buildpc.assembly.dto.TicketSummary;
import com.buildpc.assembly.service.AssemblyService;
import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/assembly-tickets")
@RequiredArgsConstructor
public class AssemblyController {

    private static final String READ = "hasAnyAuthority('assembly:process', 'order:read')";
    private static final String PROCESS = "hasAuthority('assembly:process')";
    private static final String STOCK = "hasAuthority('stock:write')";

    private final AssemblyService tickets;

    @GetMapping
    @PreAuthorize(READ)
    public PageResponse<TicketSummary> list(@RequestParam(required = false) AssemblyStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return tickets.search(status, page, size);
    }

    @GetMapping("/{code}")
    @PreAuthorize(READ)
    public TicketResponse one(@PathVariable String code) {
        return tickets.get(code);
    }

    @PostMapping("/{code}/issue")
    @PreAuthorize(STOCK)
    public TicketResponse issue(@CurrentUserId Long me, HttpServletRequest http, @PathVariable String code,
            @Valid @RequestBody IssueRequest body) {
        return tickets.issueParts(actor(me, http), code, body.serials());
    }

    @PostMapping("/{code}/replace")
    @PreAuthorize(STOCK)
    public TicketResponse replace(@CurrentUserId Long me, HttpServletRequest http, @PathVariable String code,
            @Valid @RequestBody ReplaceRequest body) {
        return tickets.replace(actor(me, http), code, body);
    }

    @PostMapping("/{code}/accept")
    @PreAuthorize(PROCESS)
    public TicketResponse accept(@CurrentUserId Long me, HttpServletRequest http, @PathVariable String code) {
        return tickets.accept(actor(me, http), code);
    }

    @PostMapping("/{code}/test")
    @PreAuthorize(PROCESS)
    public TicketResponse test(@CurrentUserId Long me, HttpServletRequest http, @PathVariable String code) {
        return tickets.startTest(actor(me, http), code);
    }

    @PostMapping("/{code}/pass")
    @PreAuthorize(PROCESS)
    public TicketResponse pass(@CurrentUserId Long me, HttpServletRequest http, @PathVariable String code,
            @Valid @RequestBody ResultRequest body) {
        return tickets.finishTest(actor(me, http), code, true, body.result());
    }

    @PostMapping("/{code}/fail")
    @PreAuthorize(PROCESS)
    public TicketResponse fail(@CurrentUserId Long me, HttpServletRequest http, @PathVariable String code,
            @Valid @RequestBody ResultRequest body) {
        return tickets.finishTest(actor(me, http), code, false, body.result());
    }

    private static Actor actor(long userId, HttpServletRequest http) {
        return new Actor(userId, http.getRemoteAddr());
    }
}
