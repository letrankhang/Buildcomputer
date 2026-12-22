package com.buildpc.order.entity;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "refund")
@Getter
@NoArgsConstructor
public class Refund {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(length = 254)
    private String approvedBy;

    private Instant approvedAt;

    public Refund(Long orderId, long amount, Instant createdAt) {
        this.orderId = orderId;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public void approve(String by, Instant time) {
        approvedBy = by;
        approvedAt = time;
    }
}
