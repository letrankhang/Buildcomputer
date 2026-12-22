package com.buildpc.order.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.order.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByCode(String code);

    Optional<Order> findByCodeAndUserId(String code, long userId);

    @Query(value = """
            select * from orders
             where status = 'PENDING' and payment_status = 'UNPAID' and expires_at <= :now
             order by expires_at limit :size for update skip locked
            """, nativeQuery = true)
    List<Order> lockExpired(Instant now, int size);
}
