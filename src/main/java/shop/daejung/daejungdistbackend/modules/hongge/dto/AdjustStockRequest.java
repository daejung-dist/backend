package shop.daejung.daejungdistbackend.modules.hongge.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

// 재고를 덮어쓰지 않고 늘리거나 줄인다. 양수는 입고, 음수는 파손·폐기 등 차감
public record AdjustStockRequest(
        @NotNull
        @Min(-10_000)
        @Max(10_000)
        Integer change
) {
}
