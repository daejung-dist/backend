package shop.daejung.daejungdistbackend.modules.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

// 가격은 받지 않는다. 금액은 서버가 상품 DB 가격으로만 계산한다
public record CreateOrderRequest(
        @NotEmpty(message = "주문할 상품이 없습니다.")
        @Size(max = 20, message = "한 번에 주문할 수 있는 상품 종류를 넘었습니다.")
        List<@NotNull @Valid Item> items,

        @NotNull(message = "배송지는 필수입니다.")
        @Valid
        Shipping shipping,

        @NotBlank(message = "입금자명은 필수입니다.")
        @Size(max = 50, message = "입금자명은 50자 이하여야 합니다.")
        String depositorName
) {
    public static final int MAX_QUANTITY_PER_ITEM = 99;

    public record Item(
            @NotNull(message = "상품은 필수입니다.")
            @Positive(message = "상품이 올바르지 않습니다.")
            Long honggeId,

            @NotNull(message = "수량은 필수입니다.")
            @Positive(message = "수량은 1개 이상이어야 합니다.")
            @Max(value = MAX_QUANTITY_PER_ITEM, message = "한 상품은 99개까지 주문할 수 있습니다.")
            Integer quantity
    ) {
    }

    public record Shipping(
            @NotBlank(message = "받는 사람은 필수입니다.")
            @Size(max = 50, message = "받는 사람은 50자 이하여야 합니다.")
            String recipientName,

            @NotBlank(message = "받는 사람 연락처는 필수입니다.")
            @Pattern(regexp = "^[0-9\\-+() ]{8,20}$", message = "연락처 형식이 올바르지 않습니다.")
            String recipientPhone,

            @NotBlank(message = "우편번호는 필수입니다.")
            @Pattern(regexp = "^[0-9]{5}$", message = "우편번호 형식이 올바르지 않습니다.")
            String zonecode,

            @NotBlank(message = "주소는 필수입니다.")
            @Size(max = 255, message = "주소가 너무 깁니다.")
            String address,

            @Size(max = 255, message = "상세주소가 너무 깁니다.")
            String detailAddress,

            @Size(max = 200, message = "배송 메모는 200자 이하여야 합니다.")
            String deliveryMemo
    ) {
    }
}
