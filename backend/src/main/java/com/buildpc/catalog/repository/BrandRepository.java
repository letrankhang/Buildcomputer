package com.buildpc.catalog.repository;

import com.buildpc.catalog.entity.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BrandRepository extends JpaRepository<Brand, Long> {

    boolean existsBySlugAndIdNot(String slug, long id);
}
