package com.buildpc.inventory.repository;

import java.util.List;

import com.buildpc.inventory.entity.ReservationId;
import com.buildpc.inventory.entity.StockReservation;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface StockReservationRepository extends JpaRepository<StockReservation, ReservationId> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from StockReservation r where r.id.reference = :reference order by r.id.variantId, r.id.warehouseId")
    List<StockReservation> lockByReference(String reference);

    List<StockReservation> findByIdReference(String reference);
}
