package com.buildpc.assembly.repository;

import java.util.Optional;

import com.buildpc.assembly.dto.AssemblyStatus;
import com.buildpc.assembly.entity.AssemblyTicket;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AssemblyTicketRepository extends JpaRepository<AssemblyTicket, Long> {

    Optional<AssemblyTicket> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AssemblyTicket t where t.orderCode = :orderCode")
    Optional<AssemblyTicket> lock(String orderCode);

    @Query("select t from AssemblyTicket t where :status is null or t.status = :status")
    Page<AssemblyTicket> search(AssemblyStatus status, Pageable page);
}
