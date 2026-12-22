package com.buildpc.order.repository;

import java.util.Optional;

import com.buildpc.order.entity.Shipment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ShipmentRepository extends JpaRepository<Shipment, Long> {

    Optional<Shipment> findFirstByOrderIdOrderByIdDesc(long orderId);
}
