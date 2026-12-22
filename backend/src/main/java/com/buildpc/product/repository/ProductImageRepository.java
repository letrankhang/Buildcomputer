package com.buildpc.product.repository;

import java.util.Collection;
import java.util.List;

import com.buildpc.product.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findByProductIdOrderByPositionAscIdAsc(long productId);

    List<ProductImage> findByProductIdInOrderByPositionAscIdAsc(Collection<Long> productIds);
}
