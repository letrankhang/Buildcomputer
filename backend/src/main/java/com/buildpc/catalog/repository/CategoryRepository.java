package com.buildpc.catalog.repository;

import java.util.List;

import com.buildpc.catalog.entity.Category;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    boolean existsByParentId(long parentId);

    boolean existsBySlugAndIdNot(String slug, long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Category c order by c.id")
    List<Category> lockAll();
}
