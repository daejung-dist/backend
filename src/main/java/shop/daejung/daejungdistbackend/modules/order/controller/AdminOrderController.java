package shop.daejung.daejungdistbackend.modules.order.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;
import shop.daejung.daejungdistbackend.modules.order.dto.AdminOrderDetailResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.AdminOrderPageResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.ShipOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.service.AdminOrderService;

@RestController
@RequestMapping("/api/v1/admin/orders")
@RequiredArgsConstructor
public class AdminOrderController {
    private final AdminOrderService adminOrderService;

    @GetMapping
    public AdminOrderPageResponse getOrders(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) OrderStatus status,
            @RequestParam(required = false) @Size(max = 50) String keyword
    ) {
        return adminOrderService.getOrders(page, size, status, keyword);
    }

    @GetMapping("/{orderNumber}")
    public AdminOrderDetailResponse getOrder(@PathVariable String orderNumber) {
        return adminOrderService.getOrder(orderNumber);
    }

    @PostMapping("/{orderNumber}/confirm-deposit")
    public AdminOrderDetailResponse confirmDeposit(Authentication authentication, @PathVariable String orderNumber) {
        return adminOrderService.confirmDeposit(extractAuthenticatedEmail(authentication), orderNumber);
    }

    @PostMapping("/{orderNumber}/prepare")
    public AdminOrderDetailResponse startPreparing(Authentication authentication, @PathVariable String orderNumber) {
        return adminOrderService.startPreparing(extractAuthenticatedEmail(authentication), orderNumber);
    }

    @PostMapping("/{orderNumber}/ship")
    public AdminOrderDetailResponse ship(
            Authentication authentication,
            @PathVariable String orderNumber,
            @RequestBody @Valid ShipOrderRequest request
    ) {
        return adminOrderService.ship(extractAuthenticatedEmail(authentication), orderNumber, request);
    }

    @PostMapping("/{orderNumber}/deliver")
    public AdminOrderDetailResponse deliver(Authentication authentication, @PathVariable String orderNumber) {
        return adminOrderService.deliver(extractAuthenticatedEmail(authentication), orderNumber);
    }

    @PostMapping("/{orderNumber}/cancel")
    public AdminOrderDetailResponse cancel(Authentication authentication, @PathVariable String orderNumber) {
        return adminOrderService.cancel(extractAuthenticatedEmail(authentication), orderNumber);
    }

    private String extractAuthenticatedEmail(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증 정보가 없습니다.");
        }
        return authentication.getName();
    }
}
