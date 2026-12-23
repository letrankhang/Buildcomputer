package com.buildpc.assembly.service;

import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;

import com.buildpc.assembly.dto.AssemblyStatus;
import com.buildpc.assembly.dto.Machine;
import com.buildpc.assembly.dto.ReplaceRequest;
import com.buildpc.assembly.dto.TicketResponse;
import com.buildpc.assembly.dto.TicketSummary;
import com.buildpc.assembly.entity.AssemblyTicket;
import com.buildpc.assembly.repository.AssemblyTicketRepository;
import com.buildpc.audit.service.ActorDirectory;
import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.inventory.dto.FaultyPart;
import com.buildpc.inventory.dto.GoodsLine;
import com.buildpc.inventory.service.StockDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AssemblyService {

    private record Step(AssemblyStatus status, String technician, String result) {
    }

    private final AssemblyTicketRepository tickets;
    private final StockDocumentService documents;
    private final ActorDirectory accounts;
    private final AuditService audit;
    private final Clock clock;

    @Transactional(readOnly = true)
    public PageResponse<TicketSummary> search(AssemblyStatus status, int page, int size) {
        var found = tickets.search(status, PageRequest.of(page, size, Sort.by("id").descending()));
        return new PageResponse<>(found.map(AssemblyService::summary).getContent(), page, size,
                found.getTotalElements());
    }

    @Transactional(readOnly = true)
    public TicketResponse get(String code) {
        return toResponse(tickets.findByOrderCode(code).orElseThrow(AssemblyException::notFound));
    }

    @Transactional
    public TicketResponse issueParts(Actor actor, String code, Map<Long, List<String>> serials) {
        return change(actor, code, ticket -> {
            move(ticket, AssemblyStatus.ASSEMBLING);
            ticket.setDocumentId(documents.issueReserved(accounts.email(actor.userId()), code, serials));
        });
    }

    @Transactional
    public TicketResponse accept(Actor actor, String code) {
        return change(actor, code, ticket -> {
            if (ticket.getStatus() == AssemblyStatus.PASSED) {
                throw AssemblyException.wrongStatus();
            }
            ticket.setTechnician(accounts.email(actor.userId()));
        });
    }

    @Transactional
    public TicketResponse startTest(Actor actor, String code) {
        return change(actor, code, ticket -> {
            requireOwn(actor, ticket);
            move(ticket, AssemblyStatus.TESTING);
        });
    }

    @Transactional
    public TicketResponse finishTest(Actor actor, String code, boolean passed, String result) {
        return change(actor, code, ticket -> {
            requireOwn(actor, ticket);
            if (ticket.getStatus() != AssemblyStatus.TESTING) {
                throw AssemblyException.wrongStatus();
            }
            move(ticket, passed ? AssemblyStatus.PASSED : AssemblyStatus.ASSEMBLING);
            ticket.setResult(result.strip());
        });
    }

    @Transactional
    public TicketResponse replace(Actor actor, String code, ReplaceRequest request) {
        var ticket = lockOpen(code);
        if (ticket.getStatus() != AssemblyStatus.ASSEMBLING) {
            throw AssemblyException.wrongStatus();
        }
        documents.replaceFaulty(accounts.email(actor.userId()), code, ticket.getDocumentId(),
                new FaultyPart(request.variantId(), request.faultySerial(), request.newSerial()));
        audit.record(actor, "PART_REPLACED", target(ticket), null, request);
        return toResponse(ticket);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void open(String code, List<Machine> machines) {
        tickets.save(new AssemblyTicket(code, machines, clock.instant()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void lock(String code) {
        tickets.lock(code);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void hold(String code, boolean onHold) {
        tickets.lock(code).ifPresent(ticket -> ticket.setOnHold(onHold));
    }

    // Why: nothing for orders without assembly, whose goods are still waiting in the warehouse.
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Long> finishedGoods(String code) {
        return tickets.lock(code).map(ticket -> {
            if (ticket.getStatus() != AssemblyStatus.PASSED) {
                throw AssemblyException.conflict("ASSEMBLY_NOT_PASSED", "Máy chưa kiểm tra đạt nên chưa giao được");
            }
            return ticket.getDocumentId();
        });
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Long> cancel(String code) {
        return tickets.lock(code).map(ticket -> {
            ticket.cancel();
            return ticket.getDocumentId();
        });
    }

    @Transactional(readOnly = true)
    public Optional<TicketSummary> find(String code) {
        return tickets.findByOrderCode(code).map(AssemblyService::summary);
    }

    @Transactional(readOnly = true)
    public Optional<Long> issuedGoods(String code) {
        return tickets.findByOrderCode(code).map(AssemblyTicket::getDocumentId);
    }

    private TicketResponse change(Actor actor, String code, Consumer<AssemblyTicket> step) {
        var ticket = lockOpen(code);
        var before = step(ticket);
        step.accept(ticket);
        audit.record(actor, "ASSEMBLY_CHANGED", target(ticket), before, step(ticket));
        return toResponse(ticket);
    }

    private AssemblyTicket lockOpen(String code) {
        var ticket = tickets.lock(code).orElseThrow(AssemblyException::notFound);
        if (ticket.getStatus() == AssemblyStatus.CANCELLED) {
            throw AssemblyException.wrongStatus();
        }
        if (ticket.isOnHold()) {
            throw AssemblyException.conflict("CANCEL_REQUESTED",
                    "Khách đang xin hủy đơn. Chờ nhân viên bán hàng trả lời khách trước");
        }
        return ticket;
    }

    private void requireOwn(Actor actor, AssemblyTicket ticket) {
        if (!accounts.email(actor.userId()).equals(ticket.getTechnician())) {
            throw AssemblyException.conflict("TICKET_NOT_YOURS", "Hãy nhận phiếu này trước khi cập nhật");
        }
    }

    private static void move(AssemblyTicket ticket, AssemblyStatus next) {
        if (!ticket.canMoveTo(next)) {
            throw AssemblyException.wrongStatus();
        }
        ticket.moveTo(next);
    }

    private TicketResponse toResponse(AssemblyTicket ticket) {
        var goods = ticket.getStatus() == AssemblyStatus.CANCELLED ? List.<GoodsLine>of()
                : documents.goods(ticket.getOrderCode(), ticket.getDocumentId());
        return new TicketResponse(summary(ticket), ticket.getMachines(), goods, ticket.getResult());
    }

    private static TicketSummary summary(AssemblyTicket ticket) {
        return new TicketSummary(ticket.getOrderCode(), ticket.getStatus(),
                ticket.getMachines().stream().mapToInt(Machine::quantity).sum(), ticket.getTechnician(),
                ticket.isOnHold(), ticket.getCreatedAt());
    }

    private static Step step(AssemblyTicket ticket) {
        return new Step(ticket.getStatus(), ticket.getTechnician(), ticket.getResult());
    }

    private static AuditTarget target(AssemblyTicket ticket) {
        return new AuditTarget("ASSEMBLY", ticket.getId(), ticket.getOrderCode());
    }
}
