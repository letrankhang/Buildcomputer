package com.buildpc.order.controller;

import com.buildpc.common.security.Actor;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.order.dto.AdminOrderResponse;
import com.buildpc.order.dto.OrderFilter;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.OrderSummary;
import com.buildpc.order.dto.PaymentRequest;
import com.buildpc.order.dto.ReasonRequest;
import com.buildpc.order.dto.ShipRequest;
import com.buildpc.order.dto.TrackingRequest;
import com.buildpc.order.dto.WarehouseChoice;
import com.buildpc.order.service.OrderProcessing;
import com.buildpc.order.service.OrderReceipt;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class OrderAdminController {

    private static final String PROCESS = "hasAuthority('order:process')";
    private static final String STOCK = "hasAuthority('stock:write')";

    private final OrderProcessing orders;
    private final OrderReceipt receipts;

    @GetMapping
    @PreAuthorize("hasAuthority('order:read')")
    public PageResponse<OrderSummary> list(@RequestParam(defaultValue = "") @Size(max = 100) String q,
            @RequestParam(required = false) OrderStatus status, @RequestParam(required = false) OrderFilter filter,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return orders.search(q, status, filter, page, size);
    }

    @GetMapping("/{code}")
    @PreAuthorize("hasAuthority('order:read')")
    public AdminOrderResponse one(@PathVariable String code) {
        return orders.get(code);
    }

    @GetMapping(value = "/{code}/receipt.pdf", produces = MediaType.APPLICATION_PDF_VALUE)
    @PreAuthorize("hasAuthority('order:read')")
    public byte[] receipt(@PathVariable String code) {
        return receipts.pdf(code);
    }

    @PostMapping("/{code}/confirm")
    @PreAuthorize(PROCESS)
    public AdminOrderResponse confirm(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code) {
        return orders.confirm(actor(me, http), code);
    }

    @PostMapping("/{code}/payment")
    @PreAuthorize("hasAuthority('payment:confirm')")
    public AdminOrderResponse payment(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code, @Valid @RequestBody PaymentRequest body) {
        return orders.confirmPayment(actor(me, http), code, body.note());
    }

    @PostMapping("/{code}/warehouse")
    @PreAuthorize(STOCK)
    public AdminOrderResponse chooseWarehouse(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code, @Valid @RequestBody WarehouseChoice body) {
        return orders.chooseWarehouse(actor(me, http), code, body.warehouseId());
    }

    @PostMapping("/{code}/ship")
    @PreAuthorize(STOCK)
    public AdminOrderResponse ship(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code, @Valid @RequestBody ShipRequest body) {
        return orders.ship(actor(me, http), code, body);
    }

    @PostMapping("/{code}/parcel")
    @PreAuthorize(STOCK)
    public AdminOrderResponse requestParcelAgain(@PathVariable String code) {
        return orders.requestParcelAgain(code);
    }

    @PostMapping("/{code}/tracking")
    @PreAuthorize(STOCK)
    public AdminOrderResponse enterTracking(@PathVariable String code, @Valid @RequestBody TrackingRequest body) {
        return orders.enterTracking(code, body);
    }

    @PostMapping("/{code}/delivery-failed")
    @PreAuthorize(PROCESS)
    public AdminOrderResponse deliveryFailed(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code, @Valid @RequestBody ReasonRequest body) {
        return orders.deliveryFailed(actor(me, http), code, body.reason());
    }

    @PostMapping("/{code}/take-back")
    @PreAuthorize(STOCK)
    public AdminOrderResponse takeBack(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code) {
        return orders.takeBack(actor(me, http), code);
    }

    @PostMapping("/{code}/complete")
    @PreAuthorize(PROCESS)
    public AdminOrderResponse complete(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code) {
        return orders.complete(actor(me, http), code);
    }

    @PostMapping("/{code}/cancel")
    @PreAuthorize(PROCESS)
    public AdminOrderResponse cancel(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code, @Valid @RequestBody ReasonRequest body) {
        return orders.cancel(actor(me, http), code, body.reason());
    }

    @PostMapping("/{code}/decline-cancel")
    @PreAuthorize(PROCESS)
    public AdminOrderResponse declineCancel(@PathVariable String code) {
        return orders.declineCancel(code);
    }

    @PostMapping("/{code}/refunds/{id}/approve")
    @PreAuthorize("hasAuthority('refund:approve')")
    public AdminOrderResponse approveRefund(@CurrentUserId Long me, HttpServletRequest http,
            @PathVariable String code, @PathVariable long id) {
        return orders.approveRefund(actor(me, http), code, id);
    }

    private static Actor actor(long userId, HttpServletRequest http) {
        return new Actor(userId, http.getRemoteAddr());
    }
}
