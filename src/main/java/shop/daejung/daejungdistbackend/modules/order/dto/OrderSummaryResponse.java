package shop.daejung.daejungdistbackend.modules.order.dto;

import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderItem;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;

import java.time.LocalDateTime;

// 주문 목록 한 줄. "홍게 A 외 1건"처럼 보여 주도록 대표 상품명과 상품 수만 담는다
public record OrderSummaryResponse(
        String orderNumber,
        OrderStatus status,
        String representativeItemName,
        int itemCount,
        Long totalAmount,
        LocalDateTime orderedAt
) {
    public static OrderSummaryResponse from(Order order) {
        OrderItem first = order.getItems().get(0);
        return new OrderSummaryResponse(
                order.getOrderNumber(),
                order.getStatus(),
                first.getHonggeName(),
                order.getItems().size(),
                order.getTotalAmount(),
                order.getOrderedAt()
        );
    }
}
