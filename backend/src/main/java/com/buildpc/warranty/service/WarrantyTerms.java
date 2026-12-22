package com.buildpc.warranty.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

import com.buildpc.warranty.dto.WarrantyItem;
import com.buildpc.warranty.repository.WarrantyItemStore.Item;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class WarrantyTerms {

    static final int RETURN_DAYS = 15;
    private static final ZoneId SHOP = ZoneId.of("Asia/Ho_Chi_Minh");

    private final Clock clock;

    static LocalDate dayOf(Instant time) {
        return time.atZone(SHOP).toLocalDate();
    }

    boolean underWarranty(Item item) {
        return item.active() && item.warrantyUntil() != null && !today().isAfter(item.warrantyUntil());
    }

    boolean returnable(Item item) {
        return item.active() && !today().isAfter(returnUntil(item));
    }

    WarrantyItem show(Item item) {
        return new WarrantyItem(item.id(), item.orderCode(), item.name(), item.serial(), item.quantity(), item.soldOn(),
                item.warrantyUntil(), returnUntil(item), item.active(), underWarranty(item), returnable(item),
                item.openTicket());
    }

    private static LocalDate returnUntil(Item item) {
        return item.soldOn().plusDays(RETURN_DAYS);
    }

    private LocalDate today() {
        return dayOf(clock.instant());
    }
}
