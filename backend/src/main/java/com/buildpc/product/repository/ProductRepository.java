package com.buildpc.product.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import com.buildpc.product.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySlug(String slug);

    @Query("select p.id from Product p where p.brandId = :brandId")
    List<Long> findIdsByBrandId(long brandId);

    boolean existsBySlugAndIdNot(String slug, long id);

    @Query("""
            select p from Product p
             where (lower(p.name) like :pattern escape '\\' or exists (
                       select 1 from ProductVariant v where v.product = p and lower(v.sku) like :pattern escape '\\'))
               and (:everywhere = true or p.categoryId in :categories)
               and (:active is null or p.active = :active)
            """)
    Page<Product> search(String pattern, boolean everywhere, Collection<Long> categories, Boolean active,
            Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> lockById(long id);
}
