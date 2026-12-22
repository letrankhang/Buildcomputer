package com.buildpc.product.entity;

import java.time.Instant;
import java.util.Map;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "product_variant")
@Getter
@Setter
@NoArgsConstructor
public class ProductVariant {

    @Id
    @Setter(AccessLevel.NONE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(updatable = false)
    private Product product;

    @Column(nullable = false, length = 50)
    private String sku;

    @Column(nullable = false, length = 100)
    private String name;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private Map<String, Object> specs;

    @Setter(AccessLevel.NONE)
    @Column(nullable = false)
    private long listPrice;

    @Setter(AccessLevel.NONE)
    private Long salePrice;

    @Setter(AccessLevel.NONE)
    private Instant saleFrom;

    @Setter(AccessLevel.NONE)
    private Instant saleUntil;

    @Column(nullable = false)
    private int position;

    @Column(nullable = false)
    private boolean active;

    @Column(nullable = false)
    private boolean comingSoon;

    @Column(nullable = false, columnDefinition = "text")
    private String searchText;

    @Version
    @Setter(AccessLevel.NONE)
    private int version;

    public void changePrice(long listPrice, Long salePrice, Instant saleFrom, Instant saleUntil) {
        this.listPrice = listPrice;
        this.salePrice = salePrice;
        this.saleFrom = saleFrom;
        this.saleUntil = saleUntil;
    }

    public long priceAt(Instant time) {
        var onSale = salePrice != null && !time.isBefore(saleFrom) && time.isBefore(saleUntil);
        return onSale ? salePrice : listPrice;
    }
}
