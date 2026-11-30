package shop.daejung.daejungdistbackend.modules.order.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// 입금 전 취소는 본문 없이 보내고, 입금 확인 뒤 취소할 때만 환불 계좌를 담는다
public record CancelOrderRequest(
        @Valid
        RefundAccountRequest refundAccount
) {
    public record RefundAccountRequest(
            @NotBlank
            @Size(max = 30)
            String bankName,

            @NotBlank
            @Pattern(regexp = "^[0-9-]{6,30}$")
            String accountNumber,

            @NotBlank
            @Size(max = 50)
            String accountHolder
    ) {
    }
}
