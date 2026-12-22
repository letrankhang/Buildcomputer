package com.buildpc.order.dto;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class OrderStatusTest {

    @Test
    void only_the_moves_of_the_specification_are_allowed() {
        var allowed = Arrays.stream(OrderStatus.values()).flatMap(from -> Arrays.stream(OrderStatus.values())
                .filter(from::canMoveTo).map(to -> from + " " + to)).collect(Collectors.toSet());
        assertThat(allowed).containsExactlyInAnyOrder("PENDING PROCESSING", "PENDING CANCELLED",
                "PROCESSING SHIPPING", "PROCESSING CANCELLED", "SHIPPING COMPLETED", "SHIPPING DELIVERY_FAILED",
                "DELIVERY_FAILED SHIPPING", "DELIVERY_FAILED CANCELLED");
    }
}
