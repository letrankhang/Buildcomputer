package com.buildpc.product;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;

import com.buildpc.product.entity.ProductVariant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ProductVariantTest {

    @ParameterizedTest
    @CsvSource({
        "2030-01-01T00:59:59.999Z, 1000",
        "2030-01-01T01:00:00Z,      900",
        "2030-01-01T01:59:59.999Z,  900",
        "2030-01-01T02:00:00Z,     1000",
    })
    void the_sale_price_starts_and_ends_on_time(Instant time, long price) {
        var variant = new ProductVariant();
        variant.changePrice(1000, 900L, Instant.parse("2030-01-01T01:00:00Z"), Instant.parse("2030-01-01T02:00:00Z"));
        assertThat(variant.priceAt(time)).isEqualTo(price);
    }
}
