package com.buildpc.order.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.order.dto.OrderQueues;
import com.buildpc.order.dto.OrderSummary;
import com.buildpc.order.dto.RevenuePeriod;
import com.buildpc.order.dto.RevenuePoint;
import com.buildpc.order.repository.OrderNumbers;
import com.buildpc.order.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderStatistics {

    private static final ZoneId SHOP = ZoneId.of("Asia/Ho_Chi_Minh");

    private final OrderNumbers numbers;
    private final OrderRepository orders;
    private final OrderViews views;

    // Why: periods without a sale are part of the answer, or a chart would hide them.
    @Transactional(readOnly = true)
    public List<RevenuePoint> revenue(LocalDate from, LocalDate to, RevenuePeriod period) {
        var known = numbers.revenue(start(from), start(to.plusDays(1)), period).stream()
                .collect(Collectors.toMap(RevenuePoint::from, Function.identity()));
        return period.startOf(from).datesUntil(to.plusDays(1), period.length())
                .map(day -> known.getOrDefault(day, new RevenuePoint(day, 0L, 0L))).toList();
    }

    @Transactional(readOnly = true)
    public OrderQueues queues() {
        return numbers.queues();
    }

    @Transactional(readOnly = true)
    public long placedOn(LocalDate day) {
        return numbers.placedSince(start(day));
    }

    @Transactional(readOnly = true)
    public List<OrderSummary> latest(int size) {
        return orders.findAll(PageRequest.of(0, size, Sort.by("id").descending())).map(views::summary).getContent();
    }

    private static Instant start(LocalDate day) {
        return day.atStartOfDay(SHOP).toInstant();
    }
}
