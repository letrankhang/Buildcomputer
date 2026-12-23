package com.buildpc.shipping.controller;

import java.util.List;

import com.buildpc.shipping.dto.CarrierInfo;
import com.buildpc.shipping.service.CarrierService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class CarrierController {

    private final CarrierService carriers;

    @GetMapping("/admin/carriers")
    @PreAuthorize("hasAuthority('stock:write')")
    public List<CarrierInfo> all() {
        return carriers.all();
    }

    @Hidden
    @PostMapping("/webhooks/shipping/{carrier}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void receive(@PathVariable String carrier, @RequestBody byte[] body, @RequestHeader HttpHeaders headers) {
        carriers.receive(carrier, body, headers);
    }
}
