package com.buildpc.builder.repository;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import com.buildpc.builder.dto.BuildLine;
import com.buildpc.builder.dto.Purpose;
import com.buildpc.builder.dto.Slot;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
@RequiredArgsConstructor
public class BuildStore {

    public record Build(long id, String name, String shareCode, Instant updatedAt) {
    }

    public record Item(long buildId, Slot slot, long variantId, int quantity, long seenPrice) {
    }

    public record Template(long id, String name, Purpose purpose, boolean active) {
    }

    private static final String BUILD = "select id, name, share_code, updated_at from pc_build where ";
    private static final String TEMPLATE = """
            select b.id, b.name, t.purpose, t.active from build_template t join pc_build b on b.id = t.build_id
            """;

    private final JdbcClient jdbc;

    public long create(Long userId, String name, Instant now) {
        return jdbc.sql("""
                insert into pc_build (user_id, name, created_at, updated_at) values (:user, :name, :now, :now)
                returning id
                """).param("user", userId).param("name", name).param("now", Timestamp.from(now)).query(Long.class)
                .single();
    }

    public void rename(long id, String name, Instant now) {
        jdbc.sql("update pc_build set name = :name, updated_at = :now where id = :id").param("id", id)
                .param("name", name).param("now", Timestamp.from(now)).update();
    }

    public void replaceItems(long id, List<BuildLine> lines) {
        jdbc.sql("delete from pc_build_item where build_id = :id").param("id", id).update();
        lines.forEach(line -> jdbc.sql("""
                insert into pc_build_item (build_id, variant_id, slot, quantity, seen_price)
                values (:id, :variant, :slot, :quantity, :price)
                """).param("id", id).param("variant", line.variantId()).param("slot", line.slot().name())
                .param("quantity", line.quantity()).param("price", line.price()).update());
    }

    public Map<Long, List<Item>> items(Collection<Long> buildIds) {
        if (buildIds.isEmpty()) {
            return Map.of();
        }
        return jdbc.sql("""
                select build_id, slot, variant_id, quantity, seen_price from pc_build_item
                 where build_id in (:ids) order by variant_id
                """).param("ids", buildIds).query(Item.class).list().stream()
                .collect(Collectors.groupingBy(Item::buildId));
    }

    // Why: held until the end of the transaction, so two saves cannot mix their parts.
    public Optional<Build> lockOwn(long id, long userId) {
        return jdbc.sql(BUILD + "id = :id and user_id = :user for update").param("id", id).param("user", userId)
                .query(Build.class).optional();
    }

    public Optional<Build> shared(String code) {
        return jdbc.sql(BUILD + "share_code = :code").param("code", code).query(Build.class).optional();
    }

    public List<Build> ofUser(long userId, int page, int size) {
        return jdbc.sql(BUILD + "user_id = :user order by id desc limit :size offset :skip").param("user", userId)
                .param("size", size).param("skip", (long) page * size).query(Build.class).list();
    }

    public long countOf(long userId) {
        return jdbc.sql("select count(*) from pc_build where user_id = :user").param("user", userId)
                .query(Long.class).single();
    }

    public void share(long id, String code) {
        jdbc.sql("update pc_build set share_code = :code where id = :id").param("id", id).param("code", code).update();
    }

    public void delete(long id) {
        jdbc.sql("delete from pc_build where id = :id").param("id", id).update();
    }

    public void addTemplate(long id, Purpose purpose) {
        jdbc.sql("insert into build_template (build_id, purpose, active) values (:id, :purpose, true)")
                .param("id", id).param("purpose", purpose.name()).update();
    }

    public void changeTemplate(long id, Purpose purpose, boolean active) {
        jdbc.sql("update build_template set purpose = :purpose, active = :active where build_id = :id").param("id", id)
                .param("purpose", purpose.name()).param("active", active).update();
    }

    public Optional<Template> template(long id) {
        return jdbc.sql(TEMPLATE + " where b.id = :id").param("id", id).query(Template.class).optional();
    }

    public List<Template> templates() {
        return jdbc.sql(TEMPLATE + " order by b.id desc").query(Template.class).list();
    }
}
