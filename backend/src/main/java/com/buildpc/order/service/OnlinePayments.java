package com.buildpc.order.service;

import java.net.URI;
import java.time.Clock;

import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.dto.PaymentStatus;
import com.buildpc.order.entity.Payment;
import com.buildpc.order.repository.OrderRepository;
import com.buildpc.order.repository.PaymentRepository;
import com.buildpc.payment.client.GatewayResult;
import com.buildpc.payment.dto.PaymentOutcome;
import com.buildpc.payment.service.GatewayService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

@Service
@RequiredArgsConstructor
public class OnlinePayments {

    private final GatewayService gateways;
    private final OrderRepository orders;
    private final PaymentRepository payments;
    private final OrderWorkflow workflow;
    private final OrderProperties properties;
    private final TransactionTemplate transaction;
    private final Clock clock;

    public URI open(long userId, String code, String provider) {
        var order = orders.findByCodeAndUserId(code, userId).orElseThrow(() -> OrderException.notFound("đơn hàng này"));
        if (order.payableOnlineUntil().filter(clock.instant()::isBefore).isEmpty()) {
            throw OrderException.wrongStatus();
        }
        return gateways.open(provider, code, order.getTotal(),
                URI.create(properties.siteUrl() + "/don-hang/" + code + "/thanh-toan"));
    }

    public void receive(String provider, byte[] body, HttpHeaders headers) {
        settle(provider, gateways.read(provider, body, headers));
    }

    @Scheduled(fixedDelayString = "5m", initialDelayString = "5m")
    public void askForMissedResults() {
        gateways.missedResults().forEach((provider, results) ->
                results.forEach(result -> settle(provider, result)));
    }

    private void settle(String provider, GatewayResult result) {
        transaction.executeWithoutResult(status -> gateways.orderOfNew(provider, result)
                .ifPresent(code -> gateways.decide(provider, result, accept(code, provider, result))));
    }

    private PaymentOutcome accept(String code, String provider, GatewayResult result) {
        var order = orders.lockByCode(code).orElseThrow();
        if (order.getTotal() != result.amount()) {
            return PaymentOutcome.WRONG_AMOUNT;
        }
        if (order.getPaymentStatus() != PaymentStatus.UNPAID) {
            return PaymentOutcome.EXTRA;
        }
        order.setPaymentStatus(PaymentStatus.PAID);
        payments.save(new Payment(order.getId(), order.getPaymentMethod(), result.amount(), result.transactionId(),
                gateways.name(provider), clock.instant()));
        if (order.getStatus() == OrderStatus.CANCELLED) {
            workflow.requestRefund(order, result.amount());
        }
        return PaymentOutcome.ACCEPTED;
    }
}
