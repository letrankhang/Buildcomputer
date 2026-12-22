package com.buildpc.inventory.repository;

import com.buildpc.inventory.entity.StockMovement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long> {

    @EntityGraph(attributePaths = "document")
    @Query("select m from StockMovement m where :variantId is null or m.variantId = :variantId")
    Page<StockMovement> search(Long variantId, Pageable page);
}
