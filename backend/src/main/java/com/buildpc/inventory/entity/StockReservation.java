package com.buildpc.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "stock_reservation")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockReservation {

    @EmbeddedId
    private ReservationId id;

    @Column(nullable = false)
    private int quantity;

    public StockReservation(ReservationId id, int quantity) {
        this.id = id;
        this.quantity = quantity;
    }

    public void add(int more) {
        quantity += more;
    }
}
