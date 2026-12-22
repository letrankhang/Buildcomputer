package com.buildpc.order.entity;

import java.time.Instant;

import com.buildpc.order.dto.OrderStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "order_status_history")
@Getter
@NoArgsConstructor
public class OrderStatusChange {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private OrderStatus status;

    @Column(nullable = false, length = 500)
    private String note;

    @Column(length = 254)
    private String changedBy;

    @Column(nullable = false)
    private Instant changedAt;

    public OrderStatusChange(OrderStatus status, String note, String changedBy, Instant changedAt) {
        this.status = status;
        this.note = note;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }
}
