package com.buildpc.report.service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;

import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.service.OrderCompleted;
import com.buildpc.report.repository.DailySales;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class SalesLedger {

    static final ZoneId SHOP = ZoneId.of("Asia/Ho_Chi_Minh");

    private final DailySales sales;

    // Why: always in the order of the variants, so two orders cannot wait for each other.
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void add(OrderCompleted order) {
        var day = LocalDate.ofInstant(order.at(), SHOP);
        order.lines().stream().sorted(Comparator.comparing(OrderLine::variantId)).forEach(line -> sales.add(day,
                line.variantId(), line.quantity(), line.unitPrice() * line.quantity() - line.discount()));
    }
}
