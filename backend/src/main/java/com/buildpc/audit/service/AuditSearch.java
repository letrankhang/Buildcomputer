package com.buildpc.audit.service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.TreeSet;

import com.buildpc.audit.dto.AuditEntryResponse;
import com.buildpc.audit.dto.AuditEntryResponse.Change;
import com.buildpc.audit.entity.AuditLog;
import com.buildpc.audit.repository.AuditLogRepository;
import com.buildpc.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class AuditSearch {

    private static final ZoneId SHOP = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final LocalDate FIRST_DAY = LocalDate.of(2000, 1, 1);
    private static final LocalDate LAST_DAY = LocalDate.of(9999, 1, 1);

    private final AuditLogRepository entries;
    private final JsonMapper json;

    @Transactional(readOnly = true)
    public PageResponse<AuditEntryResponse> search(String actor, String action, LocalDate from, LocalDate to,
            int page, int size) {
        var pattern = "%" + actor.strip().toLowerCase(Locale.ROOT).replaceAll("([\\\\%_])", "\\\\$1") + "%";
        var found = entries.search(pattern, action, startOf(from, FIRST_DAY, 0), startOf(to, LAST_DAY, 1),
                PageRequest.of(page, size, Sort.by("createdAt", "id").descending()));
        return new PageResponse<>(found.map(this::toResponse).getContent(), page, size, found.getTotalElements());
    }

    // Why: dates far outside the range of PostgreSQL would fail the query.
    private static Instant startOf(LocalDate day, LocalDate missing, int plusDays) {
        var inRange = day == null || day.isBefore(FIRST_DAY) || day.isAfter(LAST_DAY) ? missing : day;
        return inRange.plusDays(plusDays).atStartOfDay(SHOP).toInstant();
    }

    private AuditEntryResponse toResponse(AuditLog entry) {
        return new AuditEntryResponse(entry.getId(), entry.getCreatedAt(), entry.getActorEmail(), entry.getAction(),
                entry.getTargetType(), entry.getTargetId(), entry.getTargetLabel(), entry.getIp(),
                changes(read(entry.getBeforeData()), read(entry.getAfterData())));
    }

    private JsonNode read(String data) {
        return json.readTree(data == null ? "{}" : data);
    }

    private static List<Change> changes(JsonNode before, JsonNode after) {
        var fields = new TreeSet<>(before.propertyNames());
        fields.addAll(after.propertyNames());
        var changes = new ArrayList<Change>();
        for (var field : fields) {
            var old = text(before.path(field));
            var now = text(after.path(field));
            if (!Objects.equals(old, now)) {
                changes.add(new Change(field, old, now));
            }
        }
        return changes;
    }

    private static String text(JsonNode value) {
        if (value.isMissingNode() || value.isNull() || value.isArray() && value.isEmpty()) {
            return null;
        }
        if (value.isArray()) {
            return String.join(", ", value.valueStream().map(JsonNode::asString).toList());
        }
        return value.isValueNode() ? value.asString() : value.toString();
    }
}
