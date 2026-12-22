package com.buildpc.contact.controller;

import java.time.Duration;

import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
import com.buildpc.contact.dto.ContactHandledRequest;
import com.buildpc.contact.dto.ContactMessage;
import com.buildpc.contact.dto.ContactRequest;
import com.buildpc.contact.service.ContactService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1")
public class ContactController {

    private static final Limit PER_ADDRESS = new Limit(5, Duration.ofHours(1));

    private final ContactService contacts;
    private final RateLimiter limiter;

    @PostMapping("/contact")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void send(HttpServletRequest http, @Valid @RequestBody ContactRequest body) {
        limiter.take("contact:" + http.getRemoteAddr(), PER_ADDRESS);
        contacts.send(body);
    }

    @GetMapping("/admin/contacts")
    @PreAuthorize("hasAuthority('contact:manage')")
    public PageResponse<ContactMessage> search(@RequestParam(defaultValue = "false") boolean handled,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return contacts.search(handled, page, size);
    }

    @PostMapping("/admin/contacts/{id}/handled")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('contact:manage')")
    public void handle(@CurrentUserId Long me, @PathVariable long id, @Valid @RequestBody ContactHandledRequest body) {
        contacts.handle(me, id, body.note());
    }
}
