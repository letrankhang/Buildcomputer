package com.buildpc.payment.client;

import java.net.URI;
import java.util.Optional;

import org.springframework.http.HttpHeaders;

public interface PaymentGateway {

    String code();

    String name();

    // Why: gateways refuse a reference they have seen, so each attempt has its own.
    URI open(long reference, long amount, String description, URI returnTo);

    // Why: the signature covers the bytes as sent, not what a parser makes of them.
    Optional<GatewayResult> read(byte[] body, HttpHeaders headers);

    Optional<GatewayResult> ask(long reference);
}
