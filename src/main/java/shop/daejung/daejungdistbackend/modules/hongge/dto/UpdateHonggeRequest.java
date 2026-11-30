package shop.daejung.daejungdistbackend.modules.hongge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

// 관리자 상품 정보 수정. 재고는 동시 주문과 겹치지 않도록 별도 API(증감)로만 바꾼다
public record UpdateHonggeRequest(
        @NotBlank
        @Size(max = 100)
        String name,

        // 0원이나 터무니없는 금액이 실수로 저장되지 않게 범위를 둔다
        @NotNull
        @Min(1)
        @Max(100_000_000)
        Long price,

        @Size(max = 255)
        String description
) {
}
