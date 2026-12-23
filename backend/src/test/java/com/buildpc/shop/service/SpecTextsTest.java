package com.buildpc.shop.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.buildpc.catalog.dto.SpecKind;
import com.buildpc.catalog.dto.SpecResponse;

class SpecTextsTest {

    @ParameterizedTest
    @CsvSource({ "512, GB, 512 GB", "1000, GB, 1 TB", "2048, GB, 2 TB", "1500, GB, 1500 GB", "1000, W, 1000 W",
            "2.5, kg, '2,5 kg'", "8, , 8" })
    void shows_a_number_the_way_shops_write_it(String value, String unit, String shown) {
        var spec = new SpecResponse(1L, 1L, "code", "Label", SpecKind.NUMBER, unit, List.of(), false, false, null,
                null, true, false, 1);
        assertThat(SpecTexts.show(spec, value)).isEqualTo(shown);
    }
}
