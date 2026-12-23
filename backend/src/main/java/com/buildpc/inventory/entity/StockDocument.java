package com.buildpc.inventory.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import com.buildpc.inventory.dto.DocumentStatus;
import com.buildpc.inventory.dto.DocumentType;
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
@Table(name = "stock_document")
@Getter
@Setter
@NoArgsConstructor
public class StockDocument {

    @Id
    @Setter(AccessLevel.NONE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 16)
    private DocumentType type;

    @Setter(AccessLevel.NONE)
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private DocumentStatus status = DocumentStatus.DRAFT;

    @Column(nullable = false)
    private Long warehouseId;

    private Long toWarehouseId;

    private Long supplierId;

    @Column(nullable = false, length = 500)
    private String reason;

    @Column(nullable = false, updatable = false, length = 254)
    private String createdBy;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Setter(AccessLevel.NONE)
    @Column(length = 254)
    private String approvedBy;

    @Setter(AccessLevel.NONE)
    private Instant approvedAt;

    @Setter(AccessLevel.NONE)
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "document_id", nullable = false, updatable = false)
    @OrderBy("id")
    private List<StockDocumentLine> lines = new ArrayList<>();

    @Version
    @Setter(AccessLevel.NONE)
    private int version;

    public void replaceLines(List<StockDocumentLine> replacement) {
        lines.clear();
        lines.addAll(replacement);
    }

    public void approve(String by, Instant time) {
        status = DocumentStatus.APPROVED;
        approvedBy = by;
        approvedAt = time;
    }

    public void cancel() {
        status = DocumentStatus.CANCELLED;
    }

    public String code() {
        var prefix = switch (type) {
            case RECEIPT -> "PN";
            case ISSUE -> "PX";
            case STOCKTAKE -> "KK";
            case RETURN -> "PH";
            case TRANSFER -> "CK";
        };
        return prefix + "%06d".formatted(id);
    }
}
