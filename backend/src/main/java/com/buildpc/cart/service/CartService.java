package com.buildpc.cart.service;

import java.time.Clock;
import java.time.Duration;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

import com.buildpc.cart.dto.CartAssembly;
import com.buildpc.cart.dto.CartLine;
import com.buildpc.cart.dto.CartProblem;
import com.buildpc.cart.dto.CartResponse;
import com.buildpc.cart.dto.MergeResponse;
import com.buildpc.cart.repository.CartStore;
import com.buildpc.cart.repository.CartStore.Item;
import com.buildpc.common.security.SecretHash;
import com.buildpc.inventory.service.StockService;
import com.buildpc.product.dto.VariantOffer;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.Goods;
import com.buildpc.promotion.service.DiscountService;
import com.buildpc.setting.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CartService {

    public static final Duration GUEST_CART_LIFE = Duration.ofDays(30);
    private static final int MAX_QUANTITY = 99;
    private static final int MAX_LINES = 50;
    private static final int MAX_ASSEMBLIES = 10;

    private final CartStore carts;
    private final VariantCatalog catalog;
    private final StockService stocks;
    private final StoreSettingService settings;
    private final DiscountService discounts;
    private final Clock clock;

    @Transactional(readOnly = true)
    public CartResponse view(CartOwner owner) {
        var cart = find(owner);
        var items = cart.map(carts::items).orElse(List.of());
        var ids = items.stream().map(Item::variantId).toList();
        var offers = catalog.offers(ids);
        var available = stocks.available(ids);
        var lines = items.stream()
                .map(item -> toLine(item, offers.get(item.variantId()), available.get(item.variantId()))).toList();
        return new CartResponse(lines, lines.stream().mapToInt(CartLine::quantity).sum(),
                lines.stream().mapToLong(line -> line.price() * line.quantity()).sum(),
                discounts.ofCombos(lines.stream().map(line -> new Goods(line.variantId(),
                        offers.get(line.variantId()).categoryId(), line.price(), line.quantity())).toList()).all(),
                !lines.isEmpty() && lines.stream().allMatch(line -> line.problem() == null),
                cart.map(carts::assemblies).orElse(new TreeMap<>()).entrySet().stream()
                        .map(assembly -> toAssembly(assembly.getKey(), assembly.getValue(), offers)).toList(),
                settings.assemblyFee().orElse(null));
    }

    @Transactional
    public void add(CartOwner owner, long variantId, int quantity) {
        checkSold(variantId);
        var cart = open(owner);
        var quantities = quantities(cart);
        var inCart = quantities.getOrDefault(variantId, 0);
        if (inCart == 0 && quantities.size() >= MAX_LINES) {
            throw CartException.tooManyLines(MAX_LINES);
        }
        if (inCart + quantity > MAX_QUANTITY) {
            throw CartException.tooMany(MAX_QUANTITY);
        }
        checkStock(variantId, inCart + quantity, inCart);
        carts.put(cart, variantId, inCart + quantity, clock.instant());
    }

    // Why: all or nothing, half a computer is of no use.
    @Transactional
    public CartResponse addAll(long userId, Map<Long, Integer> wanted, boolean assemble) {
        var owner = new CartOwner(userId, null);
        var cart = open(owner);
        var quantities = quantities(cart);
        var offers = catalog.offers(wanted.keySet());
        var available = stocks.available(wanted.keySet());
        wanted.forEach((variantId, quantity) -> {
            var total = quantities.merge(variantId, quantity, Integer::sum);
            var offer = offers.get(variantId);
            if (offer == null || !offer.onSale()) {
                throw CartException.notSold();
            }
            if (total > MAX_QUANTITY) {
                throw CartException.tooMany(MAX_QUANTITY);
            }
            if (total > available.get(variantId)) {
                throw CartException.notEnough(offer.name(), available.get(variantId), total - quantity);
            }
            carts.put(cart, variantId, total, clock.instant());
        });
        if (quantities.size() > MAX_LINES) {
            throw CartException.tooManyLines(MAX_LINES);
        }
        if (assemble) {
            if (settings.assemblyFee().isEmpty()) {
                throw CartException.noAssembly();
            }
            if (carts.assemblies(cart).size() >= MAX_ASSEMBLIES) {
                throw CartException.tooManyAssemblies(MAX_ASSEMBLIES);
            }
            carts.addAssembly(cart, wanted);
        }
        return view(owner);
    }

    @Transactional
    public void change(CartOwner owner, long variantId, int quantity) {
        var cart = find(owner).filter(id -> quantities(id).containsKey(variantId)).orElseThrow(CartException::notSold);
        checkStock(variantId, quantity, 0);
        carts.put(cart, variantId, quantity, clock.instant());
        dropIncompleteAssemblies(cart);
    }

    @Transactional
    public void remove(CartOwner owner, Collection<Long> variantIds) {
        if (!variantIds.isEmpty()) {
            find(owner).ifPresent(cart -> {
                carts.remove(cart, variantIds);
                dropIncompleteAssemblies(cart);
            });
        }
    }

    @Transactional
    public CartResponse removeAssembly(long userId, long id) {
        var owner = new CartOwner(userId, null);
        find(owner).ifPresent(cart -> carts.removeAssembly(cart, id));
        return view(owner);
    }

    // Why: the parts come from here and not from the request, so nobody orders the assembly of anything else.
    @Transactional(readOnly = true)
    public List<Map<Long, Integer>> assemblies(long userId, Collection<Long> ids) {
        return carts.ofUser(userId).map(carts::assemblies).orElse(new TreeMap<>()).entrySet().stream()
                .filter(assembly -> ids.contains(assembly.getKey())).map(Map.Entry::getValue).toList();
    }

    private void dropIncompleteAssemblies(long cart) {
        var left = quantities(cart);
        carts.assemblies(cart).forEach((id, parts) -> {
            if (parts.entrySet().stream().allMatch(part -> left.getOrDefault(part.getKey(), 0) >= part.getValue())) {
                parts.forEach((variantId, quantity) -> left.merge(variantId, -quantity, Integer::sum));
            } else {
                carts.removeAssembly(cart, id);
            }
        });
    }

    private static CartAssembly toAssembly(long id, Map<Long, Integer> parts, Map<Long, VariantOffer> offers) {
        return new CartAssembly(id, parts.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(part -> new CartAssembly.Part(part.getKey(), offers.get(part.getKey()).name(), part.getValue()))
                .toList());
    }

    @Transactional
    public MergeResponse merge(long userId, String guestKey) {
        var guestItems = guestKey == null ? List.<Item>of() : carts.takeGuestItems(SecretHash.sha256(guestKey));
        if (guestItems.isEmpty()) {
            return new MergeResponse(0, false);
        }
        var cart = carts.openForUser(userId, clock.instant());
        var quantities = new HashMap<>(quantities(cart));
        var ids = guestItems.stream().map(Item::variantId).toList();
        var offers = catalog.offers(ids);
        var available = stocks.available(ids);
        var added = 0;
        var reduced = false;
        for (var item : guestItems) {
            var own = quantities.getOrDefault(item.variantId(), 0);
            var full = own == 0 && quantities.size() >= MAX_LINES;
            var limit = full || !offers.get(item.variantId()).onSale() ? 0
                    : Math.min(MAX_QUANTITY, available.get(item.variantId()));
            var wanted = own + item.quantity();
            var result = Math.max(own, Math.min(wanted, limit));
            reduced |= result < wanted;
            if (result > own) {
                carts.put(cart, item.variantId(), result, clock.instant());
                quantities.put(item.variantId(), result);
                added += result - own;
            }
        }
        return new MergeResponse(added, reduced);
    }

    @Transactional
    @Scheduled(fixedDelayString = "6h", initialDelayString = "10m")
    public void deleteAbandonedGuestCarts() {
        carts.deleteGuestCartsBefore(clock.instant().minus(GUEST_CART_LIFE));
    }

    private static CartLine toLine(Item item, VariantOffer offer, int available) {
        var problem = !offer.onSale() ? CartProblem.NOT_SOLD
                : available == 0 ? CartProblem.OUT_OF_STOCK
                : available < item.quantity() ? CartProblem.NOT_ENOUGH : null;
        return new CartLine(offer.variantId(), offer.sku(), offer.name(), offer.slug(), offer.imageUrl(),
                offer.priceFor(item.quantity()), offer.listPrice(), item.quantity(), problem,
                problem == CartProblem.NOT_ENOUGH ? available : null);
    }

    private void checkSold(long variantId) {
        var offer = catalog.offers(List.of(variantId)).get(variantId);
        if (offer == null || !offer.onSale()) {
            throw CartException.notSold();
        }
    }

    private void checkStock(long variantId, int wanted, int inCart) {
        var available = stocks.available(List.of(variantId)).get(variantId);
        if (available < wanted) {
            throw CartException.notEnough(available, inCart);
        }
    }

    private Map<Long, Integer> quantities(long cart) {
        return carts.items(cart).stream()
                .collect(Collectors.toMap(Item::variantId, Item::quantity, Integer::sum, HashMap::new));
    }

    private Optional<Long> find(CartOwner owner) {
        if (owner.userId() != null) {
            return carts.ofUser(owner.userId());
        }
        return Optional.ofNullable(owner.guestKey()).map(SecretHash::sha256).flatMap(carts::ofGuest);
    }

    private long open(CartOwner owner) {
        return owner.userId() != null ? carts.openForUser(owner.userId(), clock.instant())
                : carts.openForGuest(SecretHash.sha256(owner.guestKey()), clock.instant());
    }
}
