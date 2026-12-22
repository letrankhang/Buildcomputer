package com.buildpc.order.service;

import java.util.List;

public record OrderCompleted(String code, long userId, List<Long> variantIds) {
}
