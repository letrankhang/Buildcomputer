package com.buildpc.warranty.service;

import java.util.function.Function;
import java.util.stream.Collectors;

import com.buildpc.inventory.dto.GoodsLine;
import com.buildpc.inventory.service.StockDocumentService;
import com.buildpc.order.dto.OrderLine;
import com.buildpc.order.service.OrderCompleted;
import com.buildpc.warranty.repository.WarrantyItemStore;
import com.buildpc.warranty.repository.WarrantyItemStore.NewItem;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Component
@RequiredArgsConstructor
class WarrantyItems {

    private final WarrantyItemStore items;
    private final StockDocumentService documents;

    // Why: the warranty starts together with the completed order, or the customer would lose it.
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void start(OrderCompleted order) {
        var sold = order.lines().stream().collect(Collectors.toMap(OrderLine::variantId, Function.identity()));
        for (var goods : documents.goods(order.code(), order.goodsDocument())) {
            var line = sold.get(goods.variantId());
            goods.serials().forEach(serial -> items.add(item(order, goods, line, serial, 1)));
            var rest = goods.quantity() - goods.serials().size();
            if (rest > 0) {
                items.add(item(order, goods, line, null, rest));
            }
        }
    }

    // Why: the parts of a ready-made computer have no line of their own in the order.
    private static NewItem item(OrderCompleted order, GoodsLine goods, OrderLine line, String serial, int quantity) {
        var soldOn = WarrantyTerms.dayOf(order.at());
        var months = line == null ? goods.warrantyMonths() : line.warrantyMonths();
        var paid = line == null ? null
                : (Long) ((line.unitPrice() * line.quantity() - line.discount()) / line.quantity());
        return new NewItem(order.code(), order.userId(), order.phone(), order.goodsDocument(), goods.variantId(),
                line == null ? goods.name() : line.name(), serial, quantity, paid, soldOn,
                months == 0 ? null : soldOn.plusMonths(months));
    }
}
