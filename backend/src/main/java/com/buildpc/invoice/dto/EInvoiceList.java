package com.buildpc.invoice.dto;

import com.buildpc.common.web.PageResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record EInvoiceList(@NotNull @Schema(description = "False while the shop has no invoice provider")
        Boolean connected, @NotNull PageResponse<AdminEInvoice> page) {
}
