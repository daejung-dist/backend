package shop.daejung.daejungdistbackend.modules.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 회원이 나중에 기본 배송지를 바꾸거나 탈퇴해도 이미 한 주문의 배송지는 그대로 남아야 해서 주문에 복사해 둔다
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ShippingInfo {
    @Column(nullable = false, length = 50)
    private String recipientName;

    @Column(nullable = false, length = 20)
    private String recipientPhone;

    @Column(nullable = false, length = 10)
    private String zonecode;

    @Column(nullable = false)
    private String address;

    @Column
    private String detailAddress;

    @Column(length = 200)
    private String deliveryMemo;

    @Builder
    private ShippingInfo(String recipientName, String recipientPhone, String zonecode,
                         String address, String detailAddress, String deliveryMemo) {
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.zonecode = zonecode;
        this.address = address;
        this.detailAddress = detailAddress;
        this.deliveryMemo = deliveryMemo;
    }
}
