package com.buildpc.product.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "slug_history")
@Getter
@Setter
@NoArgsConstructor
public class SlugHistory {

    @Id
    private String slug;

    @Column(nullable = false)
    private Long productId;
}
