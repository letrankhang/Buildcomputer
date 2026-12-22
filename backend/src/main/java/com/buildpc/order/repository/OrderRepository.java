package com.buildpc.order.repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.buildpc.order.entity.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface OrderRepository extends JpaRepository<Order, Long> {

    String SEARCH = """
            from orders o
             where (:status = '' or o.status = :status)
               and (:filter <> 'CANCEL_REQUESTED' or o.cancel_request is not null)
               and (:filter <> 'REFUND_WAITING' or exists (
                    select 1 from refund r where r.order_id = o.id and r.approved_at is null))
               and (:text = '' or position(upper(:text) in o.code) > 0
                    or position(lower(:text) in lower(o.ship_to ->> 'recipient')) > 0
                    or :compact <> '' and position(:compact in o.ship_to ->> 'phone') > 0)
            """;

    Optional<Order> findByCode(String code);

    Optional<Order> findByCodeAndUserId(String code, long userId);

    Page<Order> findByUserIdOrderByIdDesc(long userId, Pageable page);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.code = :code")
    Optional<Order> lockByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.code = :code and o.userId = :userId")
    Optional<Order> lockOwn(String code, long userId);

    @Query(nativeQuery = true, value = "select o.* " + SEARCH + " order by o.created_at desc, o.id desc",
            countQuery = "select count(*) " + SEARCH)
    Page<Order> search(String text, String compact, String status, String filter, Pageable page);

    @Query(value = """
            select * from orders
             where status = 'PENDING' and payment_status = 'UNPAID' and expires_at <= :now
             order by expires_at limit :size for update skip locked
            """, nativeQuery = true)
    List<Order> lockExpired(Instant now, int size);
}
