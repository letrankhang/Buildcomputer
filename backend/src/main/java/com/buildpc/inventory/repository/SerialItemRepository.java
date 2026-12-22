package com.buildpc.inventory.repository;

import java.util.Collection;
import java.util.List;

import com.buildpc.inventory.entity.SerialItem;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SerialItemRepository extends JpaRepository<SerialItem, Long> {

    List<SerialItem> findByVariantIdAndSerialIn(long variantId, Collection<String> serials);

    List<SerialItem> findByDocumentId(long documentId);

    void deleteByDocumentId(long documentId);
}
