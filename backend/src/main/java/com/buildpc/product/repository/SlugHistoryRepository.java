package com.buildpc.product.repository;

import com.buildpc.product.entity.SlugHistory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SlugHistoryRepository extends JpaRepository<SlugHistory, String> {
}
