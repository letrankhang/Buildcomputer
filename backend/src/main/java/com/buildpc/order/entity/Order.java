package com.buildpc.order.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.buildpc.assembly.dto.Machine;
import com.buildpc.order.dto.InvoiceInfo;
import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.PaymentMethod;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.dto.ShipTo;
import com.buildpc.promotion.dto.Discount;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "orders")
@Getter
@Setter
@NoArgsConstructor
public class Order {

    @Id
    @Setter(AccessLevel.NONE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false, length = 16)
    private String code;

    @Column(nullable = false, updatable = false)
    private Long userId;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private OrderStatus status;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 16)
    private PaymentMethod paymentMethod;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private PaymentStatus paymentStatus = PaymentStatus.UNPAID;

    @Column(nullable = false, updatable = false)
    private long subtotal;

    @Column(nullable = false, updatable = false)
    private long discount;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private List<Discount> discounts = List.of();

    @Column(nullable = false, updatable = false)
    private long shippingFee;

    @Column(nullable = false, updatable = false)
    private long assemblyFee;

    @Column(nullable = false, updatable = false)
    private long total;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private ShipTo shipTo;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(updatable = false)
    private InvoiceInfo invoiceInfo;

    @Column(nullable = false, updatable = false, length = 500)
    private String note;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, updatable = false)
    private List<Machine> machines = List.of();

    private Instant expiresAt;

    @Column(length = 500)
    private String cancelRequest;

    @Setter(AccessLevel.NONE)
    private Instant completedAt;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Version
    private int version;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    @OrderBy("id")
    private List<OrderItem> items = new ArrayList<>();

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "order_id", nullable = false, updatable = false)
    @OrderBy("id")
    private List<OrderStatusChange> history = new ArrayList<>();

    public Optional<Instant> payableOnlineUntil() {
        return paymentMethod == PaymentMethod.ONLINE && status == OrderStatus.PENDING
                && paymentStatus == PaymentStatus.UNPAID ? Optional.of(expiresAt) : Optional.empty();
    }

    public void moveTo(OrderStatus next, String changedBy, String reason, Instant time) {
        if (status == null ? next != OrderStatus.PENDING : !status.canMoveTo(next)) {
            throw new IllegalStateException("Order " + code + " cannot go from " + status + " to " + next);
        }
        status = next;
        if (next == OrderStatus.COMPLETED) {
            completedAt = time;
        }
        history.add(new OrderStatusChange(next, reason, changedBy, time));
    }
}
