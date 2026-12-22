package com.buildpc.promotion.service;

import java.time.Clock;
import java.util.Map;
import java.util.stream.Collectors;

import com.buildpc.product.dto.FlashPrice;
import com.buildpc.product.service.FlashPrices;
import com.buildpc.promotion.repository.FlashSaleStore;
import com.buildpc.promotion.repository.FlashSaleStore.Item;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class RunningFlashSales implements FlashPrices {

    private final FlashSaleStore sales;
    private final Clock clock;

    @Override
    public Map<Long, FlashPrice> current() {
        return sales.running(clock.instant()).stream().collect(Collectors.toMap(Item::variantId, item ->
                new FlashPrice(item.promotionId(), item.price(), item.schedule().endsAt(),
                        item.quantity() - item.sold()), (cheapest, other) -> cheapest));
    }
}
