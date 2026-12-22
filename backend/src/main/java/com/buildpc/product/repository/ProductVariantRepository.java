package com.buildpc.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.buildpc.product.entity.ProductVariant;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface ProductVariantRepository extends JpaRepository<ProductVariant, Long> {

    List<ProductVariant> findByProductIdOrderByPositionAscIdAsc(long productId);

    List<ProductVariant> findByProductIdIn(Collection<Long> productIds);

    boolean existsByProductIdAndActiveTrue(long productId);

    @Query("select v.product.id from ProductVariant v where v.id = :id")
    Optional<Long> findProductId(long id);

    @EntityGraph(attributePaths = "product")
    @Query("""
            select v from ProductVariant v
             where (lower(v.sku) like :pattern escape '\\' or lower(v.product.name) like :pattern escape '\\')
               and (:everything = true or v.id in :ids)
            """)
    Page<ProductVariant> search(String pattern, boolean everything, Collection<Long> ids, Pageable page);

    @EntityGraph(attributePaths = "product")
    List<ProductVariant> findByIdIn(Collection<Long> ids);

    @EntityGraph(attributePaths = "product")
    @Query("select v from ProductVariant v where v.active and v.product.active and v.product.categoryId = :category")
    List<ProductVariant> findForSaleIn(long category);

    @EntityGraph(attributePaths = "product")
    Optional<ProductVariant> findBySkuIgnoreCase(String sku);

    boolean existsBySkuAndIdNot(String sku, long id);
}
