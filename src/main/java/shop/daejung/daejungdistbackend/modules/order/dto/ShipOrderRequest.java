package shop.daejung.daejungdistbackend.modules.order.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ShipOrderRequest(
        @NotBlank
        @Size(max = 30)
        String courier,

        // 송장번호는 고객 화면에 그대로 보이므로 영문·숫자·하이픈만 받는다
        @NotBlank
        @Pattern(regexp = "^[0-9A-Za-z-]{5,50}$")
        String trackingNumber
) {
}
