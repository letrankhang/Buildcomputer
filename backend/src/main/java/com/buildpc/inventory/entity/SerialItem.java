package com.buildpc.inventory.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "serial_item")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SerialItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long variantId;

    @Column(nullable = false, length = 64)
    private String serial;

    @Column(nullable = false)
    private Long documentId;

    public SerialItem(long variantId, String serial, long documentId) {
        this.variantId = variantId;
        this.serial = serial;
        this.documentId = documentId;
    }

    public void moveTo(long otherDocumentId) {
        documentId = otherDocumentId;
    }
}
