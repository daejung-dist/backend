package shop.daejung.daejungdistbackend.modules.order.dto;

import shop.daejung.daejungdistbackend.modules.order.config.DepositAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.CancelReason;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderItem;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;
import shop.daejung.daejungdistbackend.modules.order.domain.RefundAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.ShippingInfo;

import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailResponse(
        String orderNumber,
        OrderStatus status,
        List<Item> items,
        Long itemsAmount,
        Long shippingFee,
        Long totalAmount,
        Shipping shipping,
        String depositorName,
        LocalDateTime depositDeadline,
        DepositAccount depositAccount,
        Refund refundAccount,
        String courier,
        String trackingNumber,
        CancelReason cancelReason,
        LocalDateTime orderedAt,
        LocalDateTime paidAt,
        LocalDateTime shippedAt,
        LocalDateTime deliveredAt,
        LocalDateTime canceledAt
) {
    public static OrderDetailResponse of(Order order, DepositAccount depositAccount) {
        return new OrderDetailResponse(
                order.getOrderNumber(),
                order.getStatus(),
                order.getItems().stream().map(Item::from).toList(),
                order.getItemsAmount(),
                order.getShippingFee(),
                order.getTotalAmount(),
                Shipping.from(order.getShippingInfo()),
                order.getDepositorName(),
                order.getDepositDeadline(),
                // 입금 계좌는 아직 입금할 주문에만 보여 준다
                order.getStatus() == OrderStatus.PENDING_DEPOSIT ? depositAccount : null,
                Refund.from(order.getRefundAccount()),
                order.getCourier(),
                order.getTrackingNumber(),
                order.getCancelReason(),
                order.getOrderedAt(),
                order.getPaidAt(),
                order.getShippedAt(),
                order.getDeliveredAt(),
                order.getCanceledAt()
        );
    }

    public record Item(Long honggeId, String honggeName, Long unitPrice, Integer quantity, long subtotal) {
        static Item from(OrderItem item) {
            return new Item(item.getHonggeId(), item.getHonggeName(), item.getUnitPrice(),
                    item.getQuantity(), item.getSubtotal());
        }
    }

    public record Shipping(String recipientName, String recipientPhone, String zonecode,
                           String address, String detailAddress, String deliveryMemo) {
        static Shipping from(ShippingInfo info) {
            return new Shipping(info.getRecipientName(), info.getRecipientPhone(), info.getZonecode(),
                    info.getAddress(), info.getDetailAddress(), info.getDeliveryMemo());
        }
    }

    // 계좌번호는 화면에 그대로 내보내지 않고 끝 4자리만 남긴다
    public record Refund(String bankName, String maskedAccountNumber, String accountHolder) {
        private static final int VISIBLE_DIGITS = 4;

        static Refund from(RefundAccount account) {
            if (account == null || account.getAccountNumber() == null) {
                return null;
            }
            return new Refund(account.getBankName(), mask(account.getAccountNumber()), account.getAccountHolder());
        }

        private static String mask(String accountNumber) {
            int visibleFrom = accountNumber.length() - VISIBLE_DIGITS;
            StringBuilder masked = new StringBuilder();
            for (int i = 0; i < accountNumber.length(); i++) {
                char c = accountNumber.charAt(i);
                masked.append(i < visibleFrom && Character.isDigit(c) ? '*' : c);
            }
            return masked.toString();
        }
    }
}
