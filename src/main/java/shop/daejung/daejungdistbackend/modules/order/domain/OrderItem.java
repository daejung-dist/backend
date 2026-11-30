package shop.daejung.daejungdistbackend.modules.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "order_items")
public class OrderItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    // 상품이 나중에 바뀌거나 지워져도 주문 내역은 남아야 해서, 외래 키 대신 ID와 주문 당시 이름·가격을 복사해 둔다
    @Column(nullable = false)
    private Long honggeId;

    @Column(nullable = false)
    private String honggeName;

    @Column(nullable = false)
    private Long unitPrice;

    @Column(nullable = false)
    private Integer quantity;

    @Builder
    private OrderItem(Long honggeId, String honggeName, Long unitPrice, Integer quantity) {
        this.honggeId = honggeId;
        this.honggeName = honggeName;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    public long getSubtotal() {
        return unitPrice * quantity;
    }

    void assignTo(Order order) {
        this.order = order;
    }
}
