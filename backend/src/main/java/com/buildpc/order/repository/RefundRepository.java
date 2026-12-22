package com.buildpc.order.repository;

import java.util.Optional;

import com.buildpc.order.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    Optional<Refund> findByOrderId(long orderId);
}
