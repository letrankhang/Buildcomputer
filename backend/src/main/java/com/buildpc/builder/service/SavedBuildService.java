package com.buildpc.builder.service;

import java.util.Base64;
import java.security.SecureRandom;
import java.time.Clock;
import java.util.List;
import java.util.stream.Collectors;

import com.buildpc.builder.repository.BuildStore.Item;
import com.buildpc.builder.repository.BuildStore.Build;
import com.buildpc.builder.dto.BuildCheck;
import com.buildpc.builder.dto.BuildLine;
import com.buildpc.builder.dto.PriceChange;
import com.buildpc.builder.dto.RuleFinding;
import com.buildpc.builder.dto.RuleLevel;
import com.buildpc.builder.dto.SaveBuildRequest;
import com.buildpc.builder.dto.SavedBuild;
import com.buildpc.builder.dto.ShareLink;
import com.buildpc.builder.repository.BuildStore;
import com.buildpc.cart.dto.CartResponse;
import com.buildpc.cart.service.CartService;
import com.buildpc.common.web.PageResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SavedBuildService {

    private static final int MAX_BUILDS = 50;
    private static final int CODE_BYTES = 12;

    private final BuildStore builds;
    private final BuilderService builder;
    private final CartService carts;
    private final Clock clock;
    private final SecureRandom random = new SecureRandom();

    @Transactional(readOnly = true)
    public PageResponse<SavedBuild> ofUser(long userId, int page, int size) {
        var found = builds.ofUser(userId, page, size);
        var items = builds.items(found.stream().map(Build::id).toList());
        return new PageResponse<>(found.stream()
                .map(build -> toResponse(build, items.getOrDefault(build.id(), List.of()))).toList(), page, size,
                builds.countOf(userId));
    }

    @Transactional
    public SavedBuild get(long userId, long id) {
        return describe(own(userId, id));
    }

    @Transactional
    public SavedBuild create(long userId, SaveBuildRequest request) {
        if (builds.countOf(userId) >= MAX_BUILDS) {
            throw BuilderException.conflict("TOO_MANY_BUILDS",
                    "Bạn đã lưu " + MAX_BUILDS + " cấu hình. Hãy xóa bớt trước khi lưu thêm");
        }
        var lines = builder.check(request.items()).items();
        var id = builds.create(userId, request.name().strip(), clock.instant());
        builds.replaceItems(id, lines);
        return get(userId, id);
    }

    @Transactional
    public SavedBuild update(long userId, long id, SaveBuildRequest request) {
        own(userId, id);
        builds.replaceItems(id, builder.check(request.items()).items());
        builds.rename(id, request.name().strip(), clock.instant());
        return get(userId, id);
    }

    @Transactional
    public void delete(long userId, long id) {
        builds.delete(own(userId, id).id());
    }

    @Transactional
    public ShareLink share(long userId, long id) {
        var code = own(userId, id).shareCode();
        if (code == null) {
            var bytes = new byte[CODE_BYTES];
            random.nextBytes(bytes);
            code = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
            builds.share(id, code);
        }
        return new ShareLink(code);
    }

    @Transactional
    public void stopSharing(long userId, long id) {
        builds.share(own(userId, id).id(), null);
    }

    // Why: the name may contain a person's name, so a shared build has none.
    @Transactional(readOnly = true)
    public BuildCheck shared(String code) {
        return describe(builds.shared(code).orElseThrow(BuilderException::notFound)).check();
    }

    @Transactional
    public CartResponse addToCart(long userId, long id, boolean acceptWarnings, boolean assemble) {
        var check = describe(own(userId, id)).check();
        if (!check.purchasable()) {
            throw BuilderException.conflict("BUILD_NOT_READY", check.results().stream()
                    .filter(result -> result.level() != RuleLevel.WARNING).map(RuleFinding::message).findFirst()
                    .orElse("Cấu hình còn thiếu linh kiện bắt buộc"));
        }
        if (!check.results().isEmpty() && !acceptWarnings) {
            throw BuilderException.conflict("BUILD_WARNINGS", "Hãy đọc và đồng ý với các lưu ý của cấu hình");
        }
        return carts.addAll(userId, check.items().stream()
                .collect(Collectors.toMap(BuildLine::variantId, BuildLine::quantity)), assemble);
    }

    private Build own(long userId, long id) {
        return builds.lockOwn(id, userId).orElseThrow(BuilderException::notFound);
    }

    private SavedBuild describe(Build build) {
        return toResponse(build, builds.items(List.of(build.id())).getOrDefault(build.id(), List.of()));
    }

    private SavedBuild toResponse(Build build, List<Item> items) {
        var check = builder.recheck(items);
        var seen = items.stream().collect(Collectors.toMap(Item::variantId, Item::seenPrice));
        var changes = check.items().stream().filter(line -> !line.price().equals(seen.get(line.variantId())))
                .map(line -> new PriceChange(line.name(), seen.get(line.variantId()), line.price())).toList();
        return new SavedBuild(build.id(), build.name(), build.shareCode(), build.updatedAt(), check, changes);
    }
}
