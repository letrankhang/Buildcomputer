package com.buildpc.inventory.controller;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.dto.DocumentRequest;
import com.buildpc.inventory.dto.DocumentResponse;
import com.buildpc.inventory.dto.DocumentStatus;
import com.buildpc.inventory.dto.DocumentSummary;
import com.buildpc.inventory.dto.DocumentType;
import com.buildpc.inventory.dto.DocumentVersion;
import com.buildpc.inventory.dto.MovementResponse;
import com.buildpc.inventory.dto.StockResponse;
import com.buildpc.inventory.dto.ThresholdRequest;
import com.buildpc.inventory.dto.TransferRequest;
import com.buildpc.inventory.service.StockDocumentService;
import com.buildpc.inventory.service.StockService;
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
@RequiredArgsConstructor
public class StockController {

    private final StockService stocks;
    private final StockDocumentService documents;

    @GetMapping("/stocks")
    @PreAuthorize("hasAuthority('stock:read')")
    public PageResponse<StockResponse> stocks(
            @RequestParam(defaultValue = "") @Size(max = 100) @Pattern(regexp = "\\P{Cc}*") String q,
            @RequestParam(defaultValue = "false") boolean low, @RequestParam(required = false) Long warehouseId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return stocks.search(q, low, warehouseId, page, size);
    }

    @PutMapping("/stocks/{variantId}/threshold")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('stock:write')")
    public void threshold(@PathVariable long variantId, @Valid @RequestBody ThresholdRequest body) {
        stocks.setThreshold(variantId, body.lowThreshold());
    }

    @GetMapping("/stock-movements")
    @PreAuthorize("hasAuthority('stock:read')")
    public PageResponse<MovementResponse> movements(@RequestParam(required = false) Long variantId,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return documents.movements(variantId, page, size);
    }

    @GetMapping("/stock-documents")
    @PreAuthorize("hasAuthority('stock:read')")
    public PageResponse<DocumentSummary> documents(@RequestParam(required = false) DocumentType type,
            @RequestParam(required = false) DocumentStatus status,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return documents.search(type, status, page, size);
    }

    @GetMapping("/stock-documents/{id}")
    @PreAuthorize("hasAuthority('stock:read')")
    public DocumentResponse document(@PathVariable long id) {
        return documents.get(id);
    }

    @PostMapping("/stock-documents")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('stock:write')")
    public DocumentResponse create(@CurrentUserId Long me, @Valid @RequestBody DocumentRequest body) {
        return documents.create(me, body);
    }

    @PutMapping("/stock-documents/{id}")
    @PreAuthorize("hasAuthority('stock:write')")
    public DocumentResponse update(@PathVariable long id, @Valid @RequestBody DocumentRequest body) {
        return documents.update(id, body);
    }

    @PostMapping("/stock-transfers")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAuthority('stock:write')")
    public DocumentResponse createTransfer(@CurrentUserId Long me, @Valid @RequestBody TransferRequest body) {
        return documents.createTransfer(me, body);
    }

    @PutMapping("/stock-transfers/{id}")
    @PreAuthorize("hasAuthority('stock:write')")
    public DocumentResponse updateTransfer(@PathVariable long id, @Valid @RequestBody TransferRequest body) {
        return documents.updateTransfer(id, body);
    }

    @PostMapping("/stock-documents/{id}/cancel")
    @PreAuthorize("hasAuthority('stock:write')")
    public DocumentResponse cancel(@PathVariable long id, @Valid @RequestBody DocumentVersion body) {
        return documents.cancel(id, body.version());
    }

    @PostMapping("/stock-documents/{id}/approve")
    @PreAuthorize("hasAuthority('stock:approve')")
    public DocumentResponse approve(@CurrentUserId Long me, HttpServletRequest http, @PathVariable long id,
            @Valid @RequestBody DocumentVersion body) {
        return documents.approve(new Actor(me, http.getRemoteAddr()), id, body.version());
    }
}
