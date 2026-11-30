package shop.daejung.daejungdistbackend.modules.order.dto;

import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderItem;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;

import java.time.LocalDateTime;

// 관리자 목록 한 줄. 통장 입금 내역과 맞춰 보도록 입금자명과 금액, 기한을 함께 보여 준다
public record AdminOrderSummaryResponse(
        String orderNumber,
        OrderStatus status,
        String representativeItemName,
        int itemCount,
        Long totalAmount,
        String depositorName,
        String recipientName,
        LocalDateTime depositDeadline,
        LocalDateTime orderedAt
) {
    public static AdminOrderSummaryResponse from(Order order) {
        OrderItem first = order.getItems().get(0);
        return new AdminOrderSummaryResponse(
                order.getOrderNumber(),
                order.getStatus(),
                first.getHonggeName(),
                order.getItems().size(),
                order.getTotalAmount(),
                order.getDepositorName(),
                order.getShippingInfo().getRecipientName(),
                order.getDepositDeadline(),
                order.getOrderedAt()
        );
    }
}
