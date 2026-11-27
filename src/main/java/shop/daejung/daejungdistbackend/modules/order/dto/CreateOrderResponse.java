package shop.daejung.daejungdistbackend.modules.order.dto;

import shop.daejung.daejungdistbackend.modules.order.config.DepositAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;

import java.time.LocalDateTime;

public record CreateOrderResponse(
        String orderNumber,
        Long totalAmount,
        String depositorName,
        LocalDateTime depositDeadline,
        DepositAccount depositAccount
) {
    public static CreateOrderResponse of(Order order, DepositAccount depositAccount) {
        return new CreateOrderResponse(
                order.getOrderNumber(),
                order.getTotalAmount(),
                order.getDepositorName(),
                order.getDepositDeadline(),
                depositAccount
        );
    }
}
