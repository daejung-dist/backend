package shop.daejung.daejungdistbackend.modules.order.dto;

import org.springframework.data.domain.Page;

import java.util.List;

public record AdminOrderPageResponse(
        List<AdminOrderSummaryResponse> orders,
        int page,
        int size,
        long totalElements,
        int totalPages
) {
    public static AdminOrderPageResponse from(Page<AdminOrderSummaryResponse> page) {
        return new AdminOrderPageResponse(
                page.getContent(),
                page.getNumber() + 1,
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
