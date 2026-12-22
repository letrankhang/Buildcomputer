package com.buildpc.inventory.repository;

import java.util.Optional;

import com.buildpc.inventory.entity.Warehouse;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    Optional<Warehouse> findFirstByOrderByIdAsc();
}
