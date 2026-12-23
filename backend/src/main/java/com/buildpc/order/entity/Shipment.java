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
import lombok.Setter;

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
    @Setter
    private String carrier;

    @Column(length = 20)
    @Setter
    private String provider;

    @Column(length = 100)
    @Setter
    private String trackingCode;

    @Column(length = 500)
    @Setter
    private String failure;

    @Column(nullable = false)
    private Long documentId;

    private Long returnDocumentId;

    @Column(nullable = false, length = 254)
    private String shippedBy;

    @Column(nullable = false)
    private Instant shippedAt;

    public Shipment(Long orderId, String provider, String carrier, String trackingCode, Long documentId, String shippedBy, Instant shippedAt) {
        this.orderId = orderId;
        this.provider = provider;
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
