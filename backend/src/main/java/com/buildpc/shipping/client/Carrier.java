package com.buildpc.shipping.client;

import java.util.Optional;

import com.buildpc.shipping.dto.Parcel;
import org.springframework.http.HttpHeaders;

public interface Carrier {

    String code();

    String name();

    // Why: a call may be repeated after a lost answer, so the same key must give the same tracking code.
    String create(Parcel parcel);

    // Why: the signature covers the bytes as sent, not what a parser makes of them.
    Optional<CarrierEvent> read(byte[] body, HttpHeaders headers);
}
