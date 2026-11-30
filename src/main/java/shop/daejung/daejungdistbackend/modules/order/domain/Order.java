package shop.daejung.daejungdistbackend.modules.order.domain;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.BatchSize;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "orders", indexes = {
        @Index(name = "idx_orders_user_id", columnList = "userId"),
        @Index(name = "idx_orders_status", columnList = "status")
})
public class Order {
    public static final Duration DEPOSIT_PERIOD = Duration.ofDays(3);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // 외부에 보이는 번호는 순번 대신 추측할 수 없는 값을 써서 남의 주문번호를 짐작하지 못하게 한다
    @Column(nullable = false, unique = true, length = 20)
    private String orderNumber;

    // 회원은 탈퇴 시 바로 삭제되지만 주문 기록은 법에 따라 보관해야 해서, 외래 키 없이 ID만 둔다
    @Column(nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OrderStatus status;

    // 관리자 목록처럼 페이징하는 조회는 컬렉션을 JOIN으로 못 가져오므로, 여러 주문의 상품을 IN 쿼리 한 번으로 묶어 가져온다
    @BatchSize(size = 100)
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Column(nullable = false)
    private Long itemsAmount;

    @Column(nullable = false)
    private Long shippingFee;

    @Column(nullable = false)
    private Long totalAmount;

    @Embedded
    private ShippingInfo shippingInfo;

    @Column(nullable = false, length = 50)
    private String depositorName;

    @Column(nullable = false)
    private LocalDateTime depositDeadline;

    @Embedded
    private RefundAccount refundAccount;

    @Column(length = 30)
    private String courier;

    @Column(length = 50)
    private String trackingNumber;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private CancelReason cancelReason;

    @Column(nullable = false, updatable = false)
    private LocalDateTime orderedAt;

    private LocalDateTime paidAt;

    private LocalDateTime shippedAt;

    private LocalDateTime deliveredAt;

    private LocalDateTime canceledAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    // 고객 취소와 관리자 입금 확인이 동시에 일어나 둘 다 반영되는 일을 막는다
    @Version
    private Long version;

    @Builder
    private Order(String orderNumber, Long userId, List<OrderItem> items, Long shippingFee,
                  ShippingInfo shippingInfo, String depositorName, LocalDateTime orderedAt) {
        this.orderNumber = orderNumber;
        this.userId = userId;
        this.status = OrderStatus.PENDING_DEPOSIT;
        this.shippingFee = shippingFee;
        this.shippingInfo = shippingInfo;
        this.depositorName = depositorName;
        this.orderedAt = orderedAt;
        this.depositDeadline = orderedAt.plus(DEPOSIT_PERIOD);

        items.forEach(this::addItem);
        this.itemsAmount = this.items.stream().mapToLong(OrderItem::getSubtotal).sum();
        this.totalAmount = this.itemsAmount + shippingFee;
    }

    @PrePersist
    @PreUpdate
    public void touch() {
        this.updatedAt = LocalDateTime.now();
    }

    private void addItem(OrderItem item) {
        item.assignTo(this);
        this.items.add(item);
    }

//    상태 변경
    // 관리자가 통장 입금을 확인한 순간이 결제 승인이다
    public void confirmDeposit(LocalDateTime now) {
        requireStatus(OrderStatus.PENDING_DEPOSIT);
        this.status = OrderStatus.PAID;
        this.paidAt = now;
    }

    public void startPreparing() {
        requireStatus(OrderStatus.PAID);
        this.status = OrderStatus.PREPARING;
    }

    public void ship(String courier, String trackingNumber, LocalDateTime now) {
        requireStatus(OrderStatus.PREPARING);
        this.status = OrderStatus.SHIPPING;
        this.courier = courier;
        this.trackingNumber = trackingNumber;
        this.shippedAt = now;
    }

    public void deliver(LocalDateTime now) {
        requireStatus(OrderStatus.SHIPPING);
        this.status = OrderStatus.DELIVERED;
        this.deliveredAt = now;
    }

    // 고객은 입금 확인 단계까지만 직접 취소할 수 있다
    public void cancelByCustomer(RefundAccount refundAccount, LocalDateTime now) {
        if (status == OrderStatus.PAID) {
            if (refundAccount == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "환불받을 계좌가 필요합니다.");
            }
            this.refundAccount = refundAccount;
        } else if (status != OrderStatus.PENDING_DEPOSIT) {
            throw cannotChange();
        }
        cancel(CancelReason.CUSTOMER, now);
    }

    // 배송이 시작된 뒤에는 관리자도 이 흐름으로 취소하지 않고 반품으로 따로 처리한다
    public void cancelByAdmin(LocalDateTime now) {
        if (status != OrderStatus.PENDING_DEPOSIT && status != OrderStatus.PAID && status != OrderStatus.PREPARING) {
            throw cannotChange();
        }
        cancel(CancelReason.ADMIN, now);
    }

    // 입금 기한이 지나도록 입금되지 않은 주문을 스케줄러가 취소한다. 입금 전이라 재고는 건드릴 필요가 없다
    public void expireDeposit(LocalDateTime now) {
        requireStatus(OrderStatus.PENDING_DEPOSIT);
        if (!now.isAfter(depositDeadline)) {
            throw cannotChange();
        }
        cancel(CancelReason.DEPOSIT_EXPIRED, now);
    }

    // 재고를 바꿀 때는 상품 ID 순서로 처리한다. 주문마다 순서가 다르면 동시에 처리할 때 DB 행 잠금이 엇갈려 데드락이 날 수 있다
    public List<OrderItem> getItemsInStockLockOrder() {
        return items.stream()
                .sorted(Comparator.comparing(OrderItem::getHonggeId))
                .toList();
    }

    // 입금 확인 전에는 재고를 빼지 않으므로, 취소할 때 재고를 되돌려야 하는지 호출하는 쪽이 판단하게 한다
    public boolean isStockDeducted() {
        return status == OrderStatus.PAID || status == OrderStatus.PREPARING
                || status == OrderStatus.SHIPPING || status == OrderStatus.DELIVERED;
    }

    public boolean isOwnedBy(Long userId) {
        return this.userId.equals(userId);
    }

    private void cancel(CancelReason reason, LocalDateTime now) {
        this.status = OrderStatus.CANCELED;
        this.cancelReason = reason;
        this.canceledAt = now;
    }

    private void requireStatus(OrderStatus expected) {
        if (status != expected) {
            throw cannotChange();
        }
    }

    private ResponseStatusException cannotChange() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "현재 주문 상태에서는 처리할 수 없습니다.");
    }
}
