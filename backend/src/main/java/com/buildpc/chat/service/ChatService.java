package com.buildpc.chat.service;

import java.time.Clock;
import java.util.List;

import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.chat.dto.ChatDetail;
import com.buildpc.chat.dto.ChatMessage;
import com.buildpc.chat.dto.ChatSummary;
import com.buildpc.chat.dto.ChatThread;
import com.buildpc.chat.dto.SendMessageRequest;
import com.buildpc.chat.repository.ChatStore;
import com.buildpc.chat.repository.ChatStore.Conversation;
import com.buildpc.chat.repository.ChatStore.Row;
import com.buildpc.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ChatService {

    private final ChatStore chats;
    private final ActorDirectory accounts;
    private final ApplicationEventPublisher events;
    private final Clock clock;

    @Transactional(readOnly = true)
    public ChatThread ofCustomer(long userId, int size) {
        var conversation = chats.ofCustomer(userId);
        if (conversation.isEmpty()) {
            return new ChatThread(List.of(), false, 0);
        }
        var thread = thread(conversation.get(), size);
        return new ChatThread(thread.messages().stream().map(ChatMessage::withoutAuthor).toList(), thread.hasOlder(),
                thread.unread());
    }

    @Transactional
    public ChatMessage ask(long userId, SendMessageRequest message) {
        return add(chats.openAndLock(userId, clock.instant()), message, null).withoutAuthor();
    }

    @Transactional
    public void markRead(long userId, long messageId) {
        chats.markRead(userId, messageId);
    }

    @Transactional(readOnly = true)
    public PageResponse<ChatSummary> search(long staff, boolean waiting, int page, int size) {
        var me = accounts.email(staff);
        var found = chats.search(waiting, page, size).stream().map(row -> summary(row, me)).toList();
        return new PageResponse<>(found, page, size, chats.count(waiting));
    }

    @Transactional(readOnly = true)
    public long waiting() {
        return chats.count(true);
    }

    @Transactional(readOnly = true)
    public ChatDetail detail(long staff, long id, int size) {
        var conversation = chats.find(id).orElseThrow(ChatException::notFound);
        return new ChatDetail(summary(chats.row(id), accounts.email(staff)), thread(conversation, size));
    }

    @Transactional
    public void take(long staff, long id) {
        var conversation = chats.lock(id).orElseThrow(ChatException::notFound);
        chats.assign(id, accounts.email(staff));
        events.publishEvent(new ChatChanged(conversation.userId()));
    }

    @Transactional
    public ChatMessage reply(long staff, long id, SendMessageRequest message) {
        var conversation = chats.lock(id).orElseThrow(ChatException::notFound);
        var me = accounts.email(staff);
        if (conversation.assignee() == null) {
            chats.assign(id, me);
        } else if (!conversation.assignee().equals(me) && chats.message(id, message.clientKey()).isEmpty()) {
            throw ChatException.taken(conversation.assignee());
        }
        return add(conversation, message, me);
    }

    // Why: a client that lost the answer sends the same key again, and must not post twice.
    private ChatMessage add(Conversation conversation, SendMessageRequest message, String author) {
        return chats.message(conversation.id(), message.clientKey()).orElseGet(() -> {
            events.publishEvent(new ChatChanged(conversation.userId()));
            return chats.add(conversation.id(), message.clientKey(), author, message.content().strip(),
                    clock.instant());
        });
    }

    private ChatSummary summary(Row row, String me) {
        return new ChatSummary(row.id(), accounts.name(row.userId()), accounts.email(row.userId()), row.assignee(),
                me.equals(row.assignee()), row.waiting(), row.lastMessage(), row.lastMessageAt());
    }

    private ChatThread thread(Conversation conversation, int size) {
        var found = chats.latest(conversation.id(), size + 1);
        var hasOlder = found.size() > size;
        return new ChatThread(hasOlder ? found.subList(1, found.size()) : found, hasOlder,
                chats.unread(conversation));
    }
}
