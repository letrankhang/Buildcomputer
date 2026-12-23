package com.buildpc.inventory.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

@Entity
@Immutable
@Table(name = "stock_movement")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long warehouseId;

    @Column(nullable = false)
    private Long variantId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private StockDocument document;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private int beforeQty;

    @Column(nullable = false)
    private int afterQty;

    @Column(nullable = false, length = 254)
    private String createdBy;

    @Column(nullable = false)
    private Instant createdAt;

    public StockMovement(StockDocument document, long warehouseId, long variantId, int quantity, int afterQty,
            String createdBy, Instant createdAt) {
        this.warehouseId = warehouseId;
        this.document = document;
        this.variantId = variantId;
        this.quantity = quantity;
        this.beforeQty = afterQty - quantity;
        this.afterQty = afterQty;
        this.createdBy = createdBy;
        this.createdAt = createdAt;
    }
}
