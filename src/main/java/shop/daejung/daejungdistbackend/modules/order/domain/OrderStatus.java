package shop.daejung.daejungdistbackend.modules.order.domain;

public enum OrderStatus {
    PENDING_DEPOSIT,
    PAID,
    PREPARING,
    SHIPPING,
    DELIVERED,
    CANCELED
}
