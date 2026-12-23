package com.buildpc.shop.service;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import com.buildpc.catalog.dto.BrandResponse;
import com.buildpc.catalog.dto.CategoryNode;
import com.buildpc.catalog.dto.CategoryResponse;
import com.buildpc.catalog.dto.SpecKind;
import com.buildpc.catalog.dto.SpecResponse;
import com.buildpc.catalog.service.BrandService;
import com.buildpc.catalog.service.CategoryService;
import com.buildpc.catalog.service.SpecService;
import com.buildpc.common.web.PageResponse;
import com.buildpc.product.dto.ImageResponse;
import com.buildpc.product.dto.ShelfCount;
import com.buildpc.product.dto.ShelfFilter;
import com.buildpc.product.dto.ShelfItem;
import com.buildpc.product.dto.ShelfSort;
import com.buildpc.product.dto.VariantOffer;
import com.buildpc.product.dto.VariantResponse;
import com.buildpc.product.service.ProductService;
import com.buildpc.product.service.ShelfService;
import com.buildpc.product.service.VariantCatalog;
import com.buildpc.review.service.ReviewService;
import com.buildpc.shop.dto.Availability;
import com.buildpc.shop.dto.CategoryFilters;
import com.buildpc.shop.dto.CategoryFilters.Option;
import com.buildpc.shop.dto.CategoryFilters.SpecFilter;
import com.buildpc.shop.dto.Crumb;
import com.buildpc.shop.dto.ProductCard;
import com.buildpc.shop.dto.ShopProduct;
import com.buildpc.shop.dto.ShopVariant;
import com.buildpc.shop.dto.ShopVariant.SpecValue;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

@Service
@RequiredArgsConstructor
public class ShopService {

    public record Search(String category, String text, List<String> brands, Long minPrice, Long maxPrice,
            List<String> specs, ShelfSort sort) {
    }

    private record Place(CategoryNode category, List<Crumb> path) {

        List<Long> ids() {
            return Stream.concat(Stream.of(category), category.children().stream()).map(CategoryNode::id).toList();
        }
    }

    private static final int SUGGESTIONS = 8;
    private static final int HIGHLIGHTS = 4;

    private final CategoryService categories;
    private final BrandService brands;
    private final SpecService specs;
    private final ShelfService shelf;
    private final ProductService products;
    private final AvailabilityService availability;
    private final VariantCatalog catalog;
    private final ReviewService reviews;
    private final JsonMapper json;

    @Transactional(readOnly = true)
    public PageResponse<ProductCard> search(Search search, int page, int size) {
        var place = search.category().isEmpty() ? null : place(search.category());
        var ids = place != null ? place.ids() : places().stream().map(each -> each.category().id()).toList();
        var brandIds = brands.all().stream().filter(brand -> search.brands().contains(brand.slug()))
                .map(BrandResponse::id).toList();
        if (brandIds.isEmpty() && !search.brands().isEmpty()) {
            return new PageResponse<>(List.of(), page, size, 0L);
        }
        var specJson = place == null ? Map.<String, List<String>>of() : specJson(place, search.specs());
        return toCards(shelf.search(new ShelfFilter(ids, brandIds, List.of(), search.text(), search.minPrice(),
                search.maxPrice(), specJson, search.sort()), page, size));
    }

    @Transactional(readOnly = true)
    public List<ProductCard> cards(List<Long> productIds) {
        if (productIds.isEmpty()) {
            return List.of();
        }
        var ids = places().stream().map(each -> each.category().id()).toList();
        return toCards(shelf.search(new ShelfFilter(ids, List.of(), productIds, "", null, null, Map.of(),
                ShelfSort.NEWEST), 0, productIds.size())).items().stream()
                .sorted(Comparator.comparingInt(card -> productIds.indexOf(card.id()))).toList();
    }

    @Transactional(readOnly = true)
    public List<ProductCard> suggest(String text) {
        return text.isBlank() ? List.of() : search(new Search("", text, List.of(), null, null, List.of(),
                ShelfSort.NEWEST), 0, SUGGESTIONS).items();
    }

    @Transactional(readOnly = true)
    public CategoryFilters filters(String category) {
        var place = place(category);
        var filterable = filterable(place);
        var counted = shelf.specs(place.ids(), filterable.stream().map(SpecResponse::code).toList()).stream()
                .collect(Collectors.groupingBy(ShelfCount::key));
        var specFilters = filterable.stream().filter(spec -> counted.containsKey(spec.code()))
                .map(spec -> new SpecFilter(spec.code(), spec.label(), counted.get(spec.code()).stream()
                        .sorted(order(spec))
                        .map(each -> new Option(each.value(), SpecTexts.show(spec, each.value()), each.count()))
                        .toList()))
                .toList();
        var known = brands.all().stream().collect(Collectors.toMap(brand -> brand.id().toString(), Function.identity()));
        var brandOptions = shelf.brands(place.ids()).stream()
                .map(each -> new Option(known.get(each.value()).slug(), known.get(each.value()).name(), each.count()))
                .sorted(Comparator.comparing(Option::text, String.CASE_INSENSITIVE_ORDER)).toList();
        return new CategoryFilters(brandOptions, specFilters);
    }

    @Transactional(readOnly = true)
    public ShopProduct product(String slug) {
        var product = products.findVisible(slug).orElseThrow(ShopService::missingProduct);
        var place = places().stream().filter(each -> each.category().id().equals(product.categoryId())).findFirst()
                .orElseThrow(ShopService::missingProduct);
        var brand = brands.all().stream().filter(each -> each.id().equals(product.brandId())).findFirst().orElseThrow();
        var onSale = product.variants().stream().filter(VariantResponse::active).toList();
        var states = availability.of(onSale.stream().map(VariantResponse::id).toList());
        var offers = catalog.offers(states.keySet());
        var definitions = specs.ofCategory(product.categoryId());
        return new ShopProduct(product.id(), compareGroup(product.categoryId()), product.name(), product.slug(),
                product.description(), brand.name(), product.warrantyMonths(), product.warrantyPolicy(), place.path(),
                product.images().stream().map(ImageResponse::url).toList(),
                onSale.stream().map(variant -> toVariant(variant, offers.get(variant.id()),
                        states.get(variant.id()), definitions)).toList(), reviews.rating(product.id()));
    }

    // Why: a gaming and an office laptop share all specifications, a CPU and a RAM kit do not.
    private Long compareGroup(long categoryId) {
        return categories.all().stream().filter(category -> category.id() == categoryId)
                .map(CategoryResponse::parentId).filter(Objects::nonNull)
                .filter(parent -> specs.ofCategory(parent).size() == specs.ofCategory(categoryId).size())
                .findFirst().orElse(categoryId);
    }

    private PageResponse<ProductCard> toCards(PageResponse<ShelfItem> found) {
        var states = availability.of(found.items().stream().flatMap(item -> item.variantIds().stream()).toList());
        var definitions = found.items().stream().map(ShelfItem::categoryId).distinct()
                .collect(Collectors.toMap(Function.identity(), specs::ofCategory));
        var cards = found.items().stream().map(item -> new ProductCard(item.id(), item.name(), item.slug(),
                item.price(), item.listPrice(), item.imageUrl(), item.variantIds().size() > 1,
                AvailabilityService.best(item.variantIds().stream().map(states::get).toList()),
                highlights(item, definitions.get(item.categoryId())))).toList();
        return new PageResponse<>(cards, found.page(), found.size(), found.total());
    }

    // Why: specifications a customer filters by are the ones that tell two products apart.
    private static List<String> highlights(ShelfItem item, List<SpecResponse> definitions) {
        return definitions.stream().filter(SpecResponse::filterable).filter(spec -> spec.type() != SpecKind.BOOLEAN)
                .filter(spec -> item.specs().get(spec.code()) != null).limit(HIGHLIGHTS)
                .map(spec -> highlight(spec, SpecTexts.show(spec, item.specs().get(spec.code())))).toList();
    }

    private static String highlight(SpecResponse spec, String value) {
        var bareNumber = spec.type() == SpecKind.NUMBER && (spec.unit() == null || spec.unit().isBlank());
        return bareNumber ? spec.label() + " " + value : value;
    }

    private static ShopVariant toVariant(VariantResponse variant, VariantOffer offer, Availability state,
            List<SpecResponse> definitions) {
        var values = definitions.stream().filter(spec -> variant.specs().get(spec.code()) != null)
                .map(spec -> new SpecValue(spec.label(), SpecTexts.show(spec, variant.specs().get(spec.code()))))
                .toList();
        return new ShopVariant(variant.id(), variant.sku(), variant.name(), offer.price(), variant.listPrice(),
                offer.flash() != null ? offer.flash().until()
                        : variant.price() < variant.listPrice() ? variant.saleUntil() : null,
                offer.flash() == null ? null : offer.flash().left(), state, values);
    }

    private Map<String, List<String>> specJson(Place place, List<String> wanted) {
        var known = filterable(place).stream().collect(Collectors.toMap(SpecResponse::code, Function.identity()));
        return wanted.stream().map(item -> item.split(":", 2))
                .filter(item -> item.length == 2 && known.containsKey(item[0]))
                .flatMap(item -> SpecTexts.read(known.get(item[0]), item[1]).stream()
                        .map(value -> Map.entry(item[0], json.writeValueAsString(Map.of(item[0], value)))))
                .collect(Collectors.groupingBy(Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toList())));
    }

    private List<SpecResponse> filterable(Place place) {
        return specs.ofCategory(place.category().id()).stream().filter(SpecResponse::filterable).toList();
    }

    private static Comparator<ShelfCount> order(SpecResponse spec) {
        return spec.type() == SpecKind.NUMBER ? Comparator.comparing(each -> new BigDecimal(each.value()))
                : Comparator.comparingInt(each -> spec.options().indexOf(each.value()));
    }

    private Place place(String slug) {
        return places().stream().filter(place -> place.category().slug().equals(slug)).findFirst()
                .orElseThrow(() -> ShopException.notFound("danh mục này"));
    }

    private List<Place> places() {
        return categories.tree().stream().flatMap(root -> Stream.concat(
                Stream.of(new Place(root, List.of(crumb(root)))),
                root.children().stream().map(child -> new Place(child, List.of(crumb(root), crumb(child)))))).toList();
    }

    private static Crumb crumb(CategoryNode category) {
        return new Crumb(category.name(), category.slug());
    }

    private static ShopException missingProduct() {
        return ShopException.notFound("sản phẩm này");
    }
}
