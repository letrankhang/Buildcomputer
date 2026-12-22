package com.buildpc.product.service;

import java.util.Map;

import com.buildpc.product.dto.FlashPrice;

// Why: promotions know the products, so products can only ask for prices through this.
public interface FlashPrices {

    Map<Long, FlashPrice> current();
}
