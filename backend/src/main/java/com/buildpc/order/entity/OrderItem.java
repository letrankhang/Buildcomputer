package com.buildpc.order.entity;

import com.buildpc.order.dto.OrderLine;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "order_item")
@Getter
@NoArgsConstructor
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long variantId;

    @Column(nullable = false, length = 64)
    private String sku;

    @Column(nullable = false, length = 320)
    private String name;

    @Column(nullable = false)
    private long unitPrice;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false)
    private long discount;

    @Column(nullable = false)
    private int warrantyMonths;

    public OrderItem(OrderLine line) {
        this.variantId = line.variantId();
        this.sku = line.sku();
        this.name = line.name();
        this.unitPrice = line.unitPrice();
        this.quantity = line.quantity();
        this.discount = line.discount();
        this.warrantyMonths = line.warrantyMonths();
    }

    public OrderLine toLine() {
        return new OrderLine(variantId, sku, name, unitPrice, quantity, discount, warrantyMonths);
    }
}
