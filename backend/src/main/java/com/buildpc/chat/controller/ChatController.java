package com.buildpc.chat.controller;

import java.time.Duration;

import com.buildpc.chat.dto.ChatDetail;
import com.buildpc.chat.dto.ChatMessage;
import com.buildpc.chat.dto.ChatSummary;
import com.buildpc.chat.dto.ChatThread;
import com.buildpc.chat.dto.ReadRequest;
import com.buildpc.chat.dto.SendMessageRequest;
import com.buildpc.chat.service.ChatService;
import com.buildpc.common.ratelimit.RateLimiter;
import com.buildpc.common.ratelimit.RateLimiter.Limit;
import com.buildpc.common.security.CurrentUserId;
import com.buildpc.common.web.PageResponse;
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
public class ChatController {

    private static final Limit PER_CUSTOMER = new Limit(20, Duration.ofMinutes(1));

    private final ChatService chats;
    private final RateLimiter limiter;

    @GetMapping("/chat/messages")
    public ChatThread mine(@CurrentUserId Long me, @RequestParam(defaultValue = "50") @Min(1) @Max(1000) int size) {
        return chats.ofCustomer(me, size);
    }

    @PostMapping("/chat/messages")
    public ChatMessage ask(@CurrentUserId Long me, @Valid @RequestBody SendMessageRequest body) {
        limiter.take("chat:" + me, PER_CUSTOMER);
        return chats.ask(me, body);
    }

    @PostMapping("/chat/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markRead(@CurrentUserId Long me, @Valid @RequestBody ReadRequest body) {
        chats.markRead(me, body.messageId());
    }

    @GetMapping("/admin/chats")
    @PreAuthorize("hasAuthority('chat:reply')")
    public PageResponse<ChatSummary> search(@CurrentUserId Long me,
            @RequestParam(defaultValue = "false") boolean waiting,
            @RequestParam(defaultValue = "0") @Min(0) @Max(100_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return chats.search(me, waiting, page, size);
    }

    @GetMapping("/admin/chats/{id}")
    @PreAuthorize("hasAuthority('chat:reply')")
    public ChatDetail read(@CurrentUserId Long me, @PathVariable long id,
            @RequestParam(defaultValue = "50") @Min(1) @Max(1000) int size) {
        return chats.detail(me, id, size);
    }

    @PostMapping("/admin/chats/{id}/messages")
    @PreAuthorize("hasAuthority('chat:reply')")
    public ChatMessage reply(@CurrentUserId Long me, @PathVariable long id,
            @Valid @RequestBody SendMessageRequest body) {
        return chats.reply(me, id, body);
    }

    @PostMapping("/admin/chats/{id}/take")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAuthority('chat:reply')")
    public void take(@CurrentUserId Long me, @PathVariable long id) {
        chats.take(me, id);
    }
}
