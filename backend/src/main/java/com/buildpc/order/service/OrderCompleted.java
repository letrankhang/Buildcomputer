package com.buildpc.order.service;

import java.time.Instant;
import java.util.List;

import com.buildpc.order.dto.OrderLine;

public record OrderCompleted(String code, long userId, String phone, long goodsDocument, Instant at, long total,
        List<OrderLine> lines) {
}
