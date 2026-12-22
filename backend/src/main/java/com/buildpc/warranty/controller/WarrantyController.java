package com.buildpc.warranty.controller;

import java.io.IOException;
import java.time.Duration;
import java.util.List;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.warranty.dto.WarrantyItem;
import com.buildpc.warranty.dto.WarrantyTicketRequest;
import com.buildpc.warranty.dto.WarrantyTicketResponse;
import com.buildpc.warranty.dto.WarrantyTicketSummary;
import com.buildpc.warranty.service.WarrantyService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class WarrantyController {

    private static final Limit TICKETS = new Limit(20, Duration.ofHours(1));
    private static final Limit PHOTOS = new Limit(60, Duration.ofHours(1));

    private final WarrantyService warranty;
    private final RateLimiter limiter;

    @GetMapping("/warranty-items")
    public List<WarrantyItem> items(@CurrentUserId Long me, @RequestParam @Size(max = 16) String order) {
        return warranty.items(me, order);
    }

    @GetMapping("/warranty-tickets")
    public List<WarrantyTicketSummary> mine(@CurrentUserId Long me) {
        return warranty.mine(me);
    }

    @GetMapping("/warranty-tickets/{id}")
    public WarrantyTicketResponse one(@CurrentUserId Long me, @PathVariable long id) {
        return warranty.get(me, id);
    }

    @PostMapping("/warranty-tickets")
    @ResponseStatus(HttpStatus.CREATED)
    public WarrantyTicketResponse open(@CurrentUserId Long me, @Valid @RequestBody WarrantyTicketRequest body) {
        limiter.take("warranty:" + me, TICKETS);
        return warranty.open(me, body);
    }

    @PostMapping(value = "/warranty-tickets/{id}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public WarrantyTicketResponse addPhoto(@CurrentUserId Long me, @PathVariable long id,
            @RequestParam MultipartFile file) throws IOException {
        limiter.take("warranty-photo:" + me, PHOTOS);
        return warranty.addPhoto(me, id, file.getBytes());
    }
}
