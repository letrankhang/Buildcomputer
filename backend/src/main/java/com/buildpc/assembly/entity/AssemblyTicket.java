package com.buildpc.assembly.entity;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.buildpc.assembly.dto.AssemblyStatus;
import com.buildpc.assembly.dto.Machine;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "assembly_ticket")
@Getter
@NoArgsConstructor
public class AssemblyTicket {

    private static final Map<AssemblyStatus, Set<AssemblyStatus>> NEXT = Map.of(
            AssemblyStatus.WAITING, Set.of(AssemblyStatus.ASSEMBLING),
            AssemblyStatus.ASSEMBLING, Set.of(AssemblyStatus.TESTING),
            AssemblyStatus.TESTING, Set.of(AssemblyStatus.ASSEMBLING, AssemblyStatus.PASSED));

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 16)
    private String orderCode;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false)
    private List<Machine> machines;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(nullable = false, length = 16)
    private AssemblyStatus status = AssemblyStatus.WAITING;

    @Setter
    @Column(length = 254)
    private String technician;

    @Setter
    private Long documentId;

    @Setter
    @Column(nullable = false)
    private boolean onHold;

    @Setter
    @Column(nullable = false, length = 1000)
    private String result = "";

    @Column(nullable = false)
    private Instant createdAt;

    public AssemblyTicket(String orderCode, List<Machine> machines, Instant createdAt) {
        this.orderCode = orderCode;
        this.machines = machines;
        this.createdAt = createdAt;
    }

    public boolean canMoveTo(AssemblyStatus next) {
        return NEXT.getOrDefault(status, Set.of()).contains(next);
    }

    public void moveTo(AssemblyStatus next) {
        if (!canMoveTo(next)) {
            throw new IllegalStateException("Ticket " + orderCode + " cannot go from " + status + " to " + next);
        }
        status = next;
    }

    public void cancel() {
        status = AssemblyStatus.CANCELLED;
    }
}
