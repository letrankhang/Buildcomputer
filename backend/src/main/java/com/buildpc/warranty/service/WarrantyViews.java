package com.buildpc.warranty.service;

import com.buildpc.image.service.ImageService;
import com.buildpc.warranty.dto.WarrantyPhoto;
import com.buildpc.warranty.dto.WarrantyTicketResponse;
import com.buildpc.warranty.dto.WarrantyTicketSummary;
import com.buildpc.warranty.repository.WarrantyItemStore;
import com.buildpc.warranty.repository.WarrantyTicketStore;
import com.buildpc.warranty.repository.WarrantyTicketStore.Ticket;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
class WarrantyViews {

    private final WarrantyItemStore items;
    private final WarrantyTicketStore tickets;
    private final WarrantyTerms terms;

    WarrantyTicketResponse full(Ticket ticket) {
        var item = items.find(ticket.itemId()).orElseThrow();
        var summary = new WarrantyTicketSummary(ticket.id(), ticket.kind().code(ticket.id()), ticket.kind(),
                ticket.status(), item.orderCode(), item.name(), item.serial(), ticket.createdAt());
        var photos = tickets.photos(ticket.id()).stream().map(key ->
                new WarrantyPhoto(ImageService.largeUrl(key), ImageService.smallUrl(key))).toList();
        return new WarrantyTicketResponse(summary, ticket.cause(), ticket.quantity(), ticket.description(),
                ticket.result(), terms.show(item), photos);
    }
}
