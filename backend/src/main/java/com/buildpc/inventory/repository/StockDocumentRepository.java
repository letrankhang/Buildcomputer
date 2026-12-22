package com.buildpc.inventory.repository;

import java.util.Optional;

import com.buildpc.inventory.dto.DocumentStatus;
import com.buildpc.inventory.dto.DocumentType;
import com.buildpc.inventory.entity.StockDocument;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StockDocumentRepository extends JpaRepository<StockDocument, Long> {

    @Query("""
            select d from StockDocument d
             where (:type is null or d.type = :type) and (:status is null or d.status = :status)
            """)
    Page<StockDocument> search(DocumentType type, DocumentStatus status, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from StockDocument d where d.id = :id")
    Optional<StockDocument> lockById(long id);
}
