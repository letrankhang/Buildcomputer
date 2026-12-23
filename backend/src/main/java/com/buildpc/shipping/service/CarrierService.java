package com.buildpc.shipping.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.shipping.client.Carrier;
import com.buildpc.shipping.dto.CarrierInfo;
import com.buildpc.shipping.dto.Parcel;
import com.buildpc.shipping.dto.ParcelStep;
import com.buildpc.shipping.repository.ParcelStore;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class CarrierService {

    private final Map<String, Carrier> carriers;
    private final ParcelStore parcels;
    private final Clock clock;
    private final Counter rejected;

    CarrierService(List<Carrier> carriers, ParcelStore parcels, Clock clock, MeterRegistry registry) {
        this.carriers = carriers.stream().collect(Collectors.toMap(Carrier::code, Function.identity()));
        this.parcels = parcels;
        this.clock = clock;
        this.rejected = registry.counter("shipping.webhook.rejected");
    }

    public List<CarrierInfo> all() {
        return carriers.values().stream().map(carrier -> new CarrierInfo(carrier.code(), carrier.name()))
                .sorted(Comparator.comparing(CarrierInfo::code)).toList();
    }

    public String name(String provider) {
        return carrier(provider).name();
    }

    @Transactional(propagation = Propagation.NEVER)
    public String create(String provider, Parcel parcel) {
        return carrier(provider).create(parcel);
    }

    @Transactional
    public void receive(String provider, byte[] body, HttpHeaders headers) {
        var event = carrier(provider).read(body, headers).orElseThrow(() -> {
            rejected.increment();
            log.warn("Rejected a report of carrier {} with a wrong signature", provider);
            return ShippingException.wrongSignature();
        });
        parcels.add(provider, event.eventId(), event.trackingCode(),
                new ParcelStep(event.status(), event.place(), event.happenedAt()), clock.instant());
    }

    @Transactional(readOnly = true)
    public List<ParcelStep> journey(String provider, String trackingCode) {
        return provider == null || trackingCode == null ? List.of() : parcels.journey(provider, trackingCode);
    }

    private Carrier carrier(String provider) {
        return Optional.ofNullable(carriers.get(provider)).orElseThrow(ShippingException::unknownCarrier);
    }
}
