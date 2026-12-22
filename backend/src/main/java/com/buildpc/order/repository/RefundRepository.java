package com.buildpc.order.repository;

import java.util.List;

import com.buildpc.order.entity.Refund;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RefundRepository extends JpaRepository<Refund, Long> {

    List<Refund> findByOrderIdOrderById(long orderId);
}
