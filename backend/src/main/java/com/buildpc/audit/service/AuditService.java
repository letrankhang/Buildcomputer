package com.buildpc.audit.service;

import java.time.Clock;

import com.buildpc.audit.entity.AuditLog;
import com.buildpc.audit.repository.AuditLogRepository;
import com.buildpc.common.security.Actor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository entries;
    private final ActorDirectory actors;
    private final JsonMapper json;
    private final Clock clock;

    // Why: a change and its entry must be saved together or not at all.
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Actor actor, String action, AuditTarget target, Object before, Object after) {
        entries.save(AuditLog.builder()
                .actorId(actor.userId())
                .actorEmail(actors.email(actor.userId()))
                .action(action)
                .targetType(target.type())
                .targetId(target.id().toString())
                .targetLabel(target.label())
                .beforeData(before == null ? null : json.writeValueAsString(before))
                .afterData(after == null ? null : json.writeValueAsString(after))
                .ip(actor.ip())
                .createdAt(clock.instant())
                .build());
    }
}
