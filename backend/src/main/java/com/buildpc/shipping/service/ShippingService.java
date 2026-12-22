package com.buildpc.shipping.service;

import java.util.EnumMap;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.address.Province;
import com.buildpc.common.security.Actor;
import com.buildpc.shipping.dto.ShippingQuote;
import com.buildpc.shipping.dto.ShippingRates;
import com.buildpc.shipping.dto.ShippingRates.Rate;
import com.buildpc.shipping.repository.ShippingRateStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ShippingService {

    private final ShippingRateStore rates;
    private final AuditService audit;

    @Transactional(readOnly = true)
    public ShippingQuote quote(Province province) {
        var fee = rates.all().get(province);
        if (fee == null) {
            throw ShippingException.notServed();
        }
        return new ShippingQuote(province, fee);
    }

    @Transactional(readOnly = true)
    public ShippingRates all() {
        return new ShippingRates(rates.all().entrySet().stream().map(each -> new Rate(each.getKey(), each.getValue()))
                .toList());
    }

    @Transactional
    public ShippingRates replace(Actor actor, ShippingRates request) {
        var after = new EnumMap<Province, Long>(Province.class);
        for (var rate : request.rates()) {
            if (after.put(rate.province(), rate.fee()) != null) {
                throw ShippingException.repeated();
            }
        }
        var before = rates.all();
        if (!after.equals(before)) {
            rates.replaceAll(after);
            var same = new EnumMap<>(after);
            same.entrySet().retainAll(before.entrySet());
            before.keySet().removeAll(same.keySet());
            after.keySet().removeAll(same.keySet());
            audit.record(actor, "SHIPPING_CHANGED", new AuditTarget("SHIPPING", "ALL", "Bảng phí"), before, after);
        }
        return all();
    }
}
