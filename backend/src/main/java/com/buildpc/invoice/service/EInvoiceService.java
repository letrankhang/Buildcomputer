package com.buildpc.invoice.service;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Optional;

import com.buildpc.audit.service.AuditService;
import com.buildpc.audit.service.AuditTarget;
import com.buildpc.common.outbox.OutboxService;
import com.buildpc.common.security.Actor;
import com.buildpc.common.web.PageResponse;
import com.buildpc.invoice.client.InvoiceProvider;
import com.buildpc.invoice.client.InvoiceRejectedException;
import com.buildpc.invoice.client.IssuedInvoice;
import com.buildpc.invoice.dto.AdminEInvoice;
import com.buildpc.invoice.dto.EInvoice;
import com.buildpc.invoice.dto.EInvoiceList;
import com.buildpc.invoice.dto.InvoiceStatus;
import com.buildpc.invoice.repository.EInvoiceStore;
import com.buildpc.invoice.repository.EInvoiceStore.Row;
import com.buildpc.order.service.OrderCompleted;
import com.buildpc.order.service.RefundApproved;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionOperations;

@Service
@RequiredArgsConstructor
public class EInvoiceService {

    static final String REQUESTED = "invoice.requested";
    static final String ISSUED = "invoice.issued";
    private static final Duration LEASE = Duration.ofMinutes(2);

    record InvoiceEvent(long id) {
    }

    private final EInvoiceStore invoices;
    private final ObjectProvider<InvoiceProvider> providers;
    private final EInvoiceContent content;
    private final OutboxService outbox;
    private final AuditService audit;
    private final TransactionOperations transactions;
    private final Clock clock;

    // Why: every completed order needs its invoice, even when the provider is connected only later.
    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void prepare(OrderCompleted order) {
        request(invoices.addOriginal(order.code(), order.userId(), order.total(), clock.instant()));
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void adjust(RefundApproved refund) {
        invoices.addAdjustment(refund.code(), refund.refundId(), refund.amount(), clock.instant())
                .ifPresent(this::request);
    }

    @Transactional(readOnly = true)
    public List<EInvoice> ofOrder(long userId, String orderCode) {
        return invoices.issuedOf(orderCode, userId).stream().map(Row::invoice).map(each -> new EInvoice(each.id(),
                each.kind(), each.number(), each.amount(), each.issuedAt())).toList();
    }

    @Transactional(readOnly = true)
    public EInvoiceList search(String text, InvoiceStatus status, int page, int size) {
        var wanted = status == null ? "" : status.name();
        return new EInvoiceList(providers.getIfAvailable() != null, new PageResponse<>(
                invoices.search(text.strip(), wanted, page, size).stream().map(Row::invoice).toList(), page, size,
                invoices.count(text.strip(), wanted)));
    }

    @Transactional(readOnly = true)
    public long failed() {
        return invoices.count("", InvoiceStatus.FAILED.name());
    }

    @Transactional
    public void retry(Actor actor, long id) {
        var invoice = invoices.find(id).orElseThrow(EInvoiceException::notFound).invoice();
        if (invoice.status() == InvoiceStatus.ISSUED) {
            throw EInvoiceException.conflict("ALREADY_ISSUED", "Hóa đơn này đã được lập");
        }
        if (providers.getIfAvailable() == null) {
            throw EInvoiceException.conflict("NO_PROVIDER", "Cửa hàng chưa kết nối nhà cung cấp hóa đơn điện tử");
        }
        audit.record(actor, "INVOICE_RETRIED", new AuditTarget("INVOICE", id, invoice.orderCode()), null, null);
        request(id);
    }

    @Transactional(propagation = Propagation.NEVER)
    public byte[] pdf(long id) {
        return pdf(invoices.find(id));
    }

    @Transactional(propagation = Propagation.NEVER)
    public byte[] ownPdf(long userId, long id) {
        return pdf(invoices.find(id).filter(row -> row.userId() == userId));
    }

    @Transactional(propagation = Propagation.NEVER)
    public void issue(long id) {
        var now = clock.instant();
        var claimed = invoices.claim(id, now, now.plus(LEASE));
        if (claimed.isEmpty()) {
            if (invoices.find(id).orElseThrow().invoice().status() != InvoiceStatus.ISSUED) {
                throw new IllegalStateException("Invoice " + id + " is being issued by another worker");
            }
            return;
        }
        IssuedInvoice issued;
        try {
            var provider = providers.getObject();
            issued = provider.find(claimed.get().key()).orElseGet(() -> provider.issue(content.of(claimed.get())));
        } catch (InvoiceRejectedException e) {
            invoices.failed(id, e.getMessage());
            throw e;
        } catch (RuntimeException e) {
            invoices.failed(id, "Không kết nối được nhà cung cấp hóa đơn");
            throw e;
        }
        transactions.executeWithoutResult(status -> {
            invoices.issued(id, issued.number(), issued.issuedAt());
            outbox.publish(ISSUED, new InvoiceEvent(id));
        });
    }

    private void request(long id) {
        if (providers.getIfAvailable() != null) {
            outbox.publish(REQUESTED, new InvoiceEvent(id));
        }
    }

    private byte[] pdf(Optional<Row> row) {
        var number = row.map(Row::invoice).map(AdminEInvoice::number).orElseThrow(EInvoiceException::notFound);
        try {
            return providers.getObject().pdf(number);
        } catch (RuntimeException e) {
            throw EInvoiceException.unavailable();
        }
    }
}
