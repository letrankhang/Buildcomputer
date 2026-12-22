package com.buildpc.order.entity;

import java.time.Instant;

import com.buildpc.order.dto.PaymentMethod;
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
@Table(name = "payment")
@Getter
@NoArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private PaymentMethod method;

    @Column(nullable = false)
    private long amount;

    @Column(nullable = false, length = 500)
    private String note;

    @Column(nullable = false, length = 254)
    private String confirmedBy;

    @Column(nullable = false)
    private Instant confirmedAt;

    public Payment(Long orderId, PaymentMethod method, long amount, String note, String confirmedBy, Instant confirmedAt) {
        this.orderId = orderId;
        this.method = method;
        this.amount = amount;
        this.note = note;
        this.confirmedBy = confirmedBy;
        this.confirmedAt = confirmedAt;
    }
}
