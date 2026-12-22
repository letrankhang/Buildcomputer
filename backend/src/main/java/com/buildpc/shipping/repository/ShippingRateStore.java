package com.buildpc.shipping.repository;

import java.util.EnumMap;
import java.util.Map;

import com.buildpc.common.address.Province;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class ShippingRateStore {

    private record Row(String province, long fee) {
    }

    private final JdbcClient jdbc;

    public Map<Province, Long> all() {
        var rates = new EnumMap<Province, Long>(Province.class);
        jdbc.sql("select province, fee from shipping_rate").query(Row.class).list()
                .forEach(row -> rates.put(Province.valueOf(row.province()), row.fee()));
        return rates;
    }

    public void replaceAll(Map<Province, Long> rates) {
        jdbc.sql("lock table shipping_rate in exclusive mode").update();
        jdbc.sql("delete from shipping_rate").update();
        rates.forEach((province, fee) -> jdbc.sql("insert into shipping_rate (province, fee) values (:province, :fee)")
                .param("province", province.name()).param("fee", fee).update());
    }
}
