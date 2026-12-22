package com.buildpc.promotion.service;

import java.time.Clock;
import java.util.Comparator;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.product.dto.VariantOffer;
import com.buildpc.product.service.FlashPrices;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.promotion.dto.CurrentPromotions;
import com.buildpc.promotion.dto.CurrentPromotions.ComboOffer;
import com.buildpc.promotion.dto.CurrentPromotions.FlashOffer;
import com.buildpc.promotion.dto.CurrentPromotions.PromotedProduct;
import com.buildpc.promotion.repository.ComboStore;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CurrentPromotionService {

    private final FlashPrices flashPrices;
    private final ComboStore combos;
    private final VariantCatalog catalog;
    private final Clock clock;

    @Transactional(readOnly = true)
    public CurrentPromotions now() {
        var running = combos.running(clock.instant());
        var offers = catalog.offers(Stream.concat(flashPrices.current().keySet().stream(),
                running.stream().flatMap(combo -> combo.parts().keySet().stream())).collect(Collectors.toSet()));
        var flash = offers.values().stream().filter(offer -> offer.onSale() && offer.flash() != null)
                .sorted(Comparator.comparing(offer -> offer.flash().until()))
                .map(offer -> new FlashOffer(toProduct(offer, 1), offer.regularPrice(), offer.flash().until(),
                        offer.flash().left())).toList();
        var sets = running.stream()
                .filter(combo -> combo.parts().keySet().stream().allMatch(id -> offers.get(id).onSale()))
                .map(combo -> new ComboOffer(combo.id(), combo.schedule().name(), combo.discount(),
                        combo.schedule().endsAt(), combo.parts().entrySet().stream()
                                .map(part -> toProduct(offers.get(part.getKey()), part.getValue())).toList())).toList();
        return new CurrentPromotions(flash, sets);
    }

    private static PromotedProduct toProduct(VariantOffer offer, int quantity) {
        return new PromotedProduct(offer.variantId(), offer.name(), offer.slug(), offer.imageUrl(),
                offer.priceFor(quantity), offer.listPrice(), quantity);
    }
}
