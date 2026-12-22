package com.buildpc.order.service;

import com.buildpc.order.dto.OrderStatus;
import com.buildpc.order.entity.Refund;
import com.buildpc.order.repository.OrderRepository;
import com.buildpc.order.repository.RefundRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class OrderRefunds {

    private final OrderRepository orders;
    private final RefundRepository refunds;
    private final OrderWorkflow workflow;

    @Transactional(propagation = Propagation.MANDATORY)
    public void request(String code, long amount) {
        var order = orders.lockByCode(code).orElseThrow(() -> OrderException.notFound("đơn hàng này"));
        if (order.getStatus() != OrderStatus.COMPLETED) {
            throw OrderException.wrongStatus();
        }
        var earlier = refunds.findByOrderIdOrderById(order.getId()).stream().mapToLong(Refund::getAmount).sum();
        var left = order.getSubtotal() - order.getDiscount() - earlier;
        if (amount > left) {
            throw OrderException.conflict("REFUND_TOO_LARGE",
                    "Đơn này chỉ còn hoàn được tối đa " + MoneyText.of(left));
        }
        workflow.requestRefund(order, amount);
    }
}
