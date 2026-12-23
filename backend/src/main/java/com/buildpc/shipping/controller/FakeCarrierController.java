package com.buildpc.shipping.controller;

import com.buildpc.shipping.client.FakeCarrier;
import com.buildpc.shipping.dto.ParcelStatus;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@Hidden
@RestController
@ConditionalOnProperty("shipping.fake")
public class FakeCarrierController {

    private final FakeCarrier carrier;
    private final RestClient shop;

    FakeCarrierController(FakeCarrier carrier, @Value("${server.port}") int port) {
        this.carrier = carrier;
        this.shop = RestClient.create("http://localhost:" + port);
    }

    @PostMapping("/api/v1/fake-carrier/{trackingCode}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void report(@PathVariable String trackingCode, @RequestParam ParcelStatus status,
            @RequestParam String place) {
        var body = carrier.report(trackingCode, status, place);
        shop.post().uri("/api/v1/webhooks/shipping/" + carrier.code()).contentType(MediaType.APPLICATION_JSON)
                .header(FakeCarrier.SIGNATURE, carrier.sign(body)).body(body).retrieve().toBodilessEntity();
    }
}
