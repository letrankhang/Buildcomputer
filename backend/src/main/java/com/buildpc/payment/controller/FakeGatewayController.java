package com.buildpc.payment.controller;

import com.buildpc.payment.client.FakeGateway;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;

@Hidden
@RestController
@RequestMapping("/api/v1/fake-gateway/{reference}")
@ConditionalOnProperty("payments.fake")
public class FakeGatewayController {

    private final FakeGateway gateway;
    private final RestClient shop;

    FakeGatewayController(FakeGateway gateway, @Value("${server.port}") int port) {
        this.gateway = gateway;
        this.shop = RestClient.create("http://localhost:" + port);
    }

    @GetMapping(produces = "text/html;charset=UTF-8")
    public ResponseEntity<String> page(@PathVariable long reference) {
        return ResponseEntity.of(gateway.attempt(reference).map(attempt -> """
                <!doctype html><html lang="vi"><meta name="viewport" content="width=device-width">
                <title>Cổng thử nghiệm</title><h1>Cổng thử nghiệm</h1><p>Số tiền: %,d đồng. Không trừ tiền thật.</p>
                <form method="post"><button name="paid" value="true">Trả tiền</button>
                <button name="paid" value="false">Không trả</button></form></html>
                """.formatted(attempt.amount())));
    }

    @PostMapping
    public ResponseEntity<Void> finish(@PathVariable long reference, @RequestParam boolean paid) {
        var attempt = gateway.attempt(reference);
        if (attempt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        var body = gateway.finish(reference, paid);
        shop.post().uri("/api/v1/webhooks/payments/" + gateway.code())
                .contentType(MediaType.APPLICATION_JSON).header(FakeGateway.SIGNATURE, gateway.sign(body)).body(body)
                .retrieve().toBodilessEntity();
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(attempt.get().returnTo()).build();
    }
}
