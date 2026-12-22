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
@Table(name = "shipment")
@Getter
@NoArgsConstructor
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long orderId;

    @Column(nullable = false, length = 100)
    private String carrier;

    @Column(nullable = false, length = 100)
    private String trackingCode;

    @Column(nullable = false)
    private Long documentId;

    private Long returnDocumentId;

    @Column(nullable = false, length = 254)
    private String shippedBy;

    @Column(nullable = false)
    private Instant shippedAt;

    public Shipment(Long orderId, String carrier, String trackingCode, Long documentId, String shippedBy, Instant shippedAt) {
        this.orderId = orderId;
        this.carrier = carrier;
        this.trackingCode = trackingCode;
        this.documentId = documentId;
        this.shippedBy = shippedBy;
        this.shippedAt = shippedAt;
    }

    public void takenBack(long byDocumentId) {
        returnDocumentId = byDocumentId;
    }
}
