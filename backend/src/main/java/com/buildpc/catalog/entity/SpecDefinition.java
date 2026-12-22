package com.buildpc.catalog.entity;

import java.util.List;

import com.buildpc.catalog.dto.SpecKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "spec_definition")
@Getter
@Setter
@NoArgsConstructor
public class SpecDefinition {

    @Id
    @Setter(AccessLevel.NONE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private Long categoryId;

    @Column(nullable = false, updatable = false, length = 40)
    private String code;

    @Column(nullable = false, length = 100)
    private String label;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, updatable = false, length = 16)
    private SpecKind type;

    @Column(length = 16)
    private String unit;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<String> options;

    @Setter(AccessLevel.NONE)
    @Column(length = 40)
    private String optionGroup;

    @Column(nullable = false)
    private boolean required;

    @Setter(AccessLevel.NONE)
    @Column(length = 40)
    private String requiredIfCode;

    @Setter(AccessLevel.NONE)
    @Column(length = 60)
    private String requiredIfValue;

    @Column(nullable = false)
    private boolean filterable;

    @Setter(AccessLevel.NONE)
    @Column(nullable = false)
    private boolean builder;

    @Column(nullable = false)
    private int position;
}
