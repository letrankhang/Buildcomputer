package com.buildpc.product.dto;

import java.util.Map;

public record VariantPart(VariantOffer offer, String builderSlot, Map<String, Object> specs) {
}
