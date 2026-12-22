package com.buildpc.invoice.controller;

import java.util.List;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.invoice.dto.EInvoice;
import com.buildpc.invoice.dto.EInvoiceList;
import com.buildpc.invoice.dto.InvoiceStatus;
import com.buildpc.invoice.service.EInvoiceService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class EInvoiceController {

    private final EInvoiceService invoices;

    @GetMapping("/e-invoices")
    public List<EInvoice> mine(@CurrentUserId Long me, @RequestParam @Size(max = 16) String order) {
        return invoices.ofOrder(me, order);
    }

    @GetMapping(value = "/e-invoices/{id}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    public byte[] mineAsPdf(@CurrentUserId Long me, @PathVariable long id) {
        return invoices.ownPdf(me, id);
    }

    @GetMapping("/admin/e-invoices")
    @PreAuthorize("hasAuthority('invoice:read')")
    public EInvoiceList search(@RequestParam(defaultValue = "") @Size(max = 100) String q,
            @RequestParam(required = false) InvoiceStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return invoices.search(q, status, page, size);
    }

    @GetMapping(value = "/admin/e-invoices/{id}/file", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('invoice:read')")
    public byte[] asPdf(@PathVariable long id) {
        return invoices.pdf(id);
    }

    @PostMapping("/admin/e-invoices/{id}/retry")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @PreAuthorize("hasAuthority('invoice:retry')")
    public void retry(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id) {
        invoices.retry(new Actor(me, http.getRemoteAddr()), id);
    }
}
