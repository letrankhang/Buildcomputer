package com.buildpc.inventory.entity;

import java.util.List;

import com.buildpc.inventory.dto.DocumentType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "stock_document_line")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockDocumentLine {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long variantId;

    @Column(nullable = false)
    private int quantity;

    private Integer expected;

    private Long unitCost;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> serials;

    public StockDocumentLine(long variantId, int quantity, Integer expected, Long unitCost, List<String> serials) {
        this.variantId = variantId;
        this.quantity = quantity;
        this.expected = expected;
        this.unitCost = unitCost;
        this.serials = serials;
    }

    public int change(DocumentType type) {
        return switch (type) {
            case RECEIPT, RETURN -> quantity;
            case ISSUE, TRANSFER -> -quantity;
            case STOCKTAKE -> quantity - expected;
        };
    }
}
