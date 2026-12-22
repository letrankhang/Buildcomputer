package com.buildpc.order.service;

// Why: only for completed orders; a cancelled one was never invoiced.
public record RefundApproved(String code, long refundId, long amount) {
}
