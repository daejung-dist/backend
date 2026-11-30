package shop.daejung.daejungdistbackend.modules.order.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import shop.daejung.daejungdistbackend.modules.order.dto.CancelOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.dto.CreateOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.dto.CreateOrderResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.OrderDetailResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.OrderSummaryResponse;
import shop.daejung.daejungdistbackend.modules.order.service.OrderService;

import java.util.List;

@RestController
@RequestMapping("/api/v1/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<CreateOrderResponse> createOrder(
            Authentication authentication,
            @RequestBody @Valid CreateOrderRequest request
    ) {
        CreateOrderResponse response = orderService.createOrder(extractAuthenticatedEmail(authentication), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<OrderSummaryResponse>> getMyOrders(Authentication authentication) {
        return ResponseEntity.ok(orderService.getMyOrders(extractAuthenticatedEmail(authentication)));
    }

    @GetMapping("/{orderNumber}")
    public ResponseEntity<OrderDetailResponse> getMyOrder(
            Authentication authentication,
            @PathVariable String orderNumber
    ) {
        return ResponseEntity.ok(orderService.getMyOrder(extractAuthenticatedEmail(authentication), orderNumber));
    }

    @PostMapping("/{orderNumber}/cancel")
    public ResponseEntity<OrderDetailResponse> cancelMyOrder(
            Authentication authentication,
            @PathVariable String orderNumber,
            @RequestBody(required = false) @Valid CancelOrderRequest request
    ) {
        String email = extractAuthenticatedEmail(authentication);
        return ResponseEntity.ok(orderService.cancelMyOrder(email, orderNumber, request));
    }

    // 고객 취소와 관리자 처리가 동시에 들어와 한쪽이 밀리면 500 대신 상태가 바뀌었다고 알린다
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    public ResponseEntity<Void> handleConcurrentUpdate() {
        return ResponseEntity.status(HttpStatus.CONFLICT).build();
    }

    private String extractAuthenticatedEmail(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증 정보가 없습니다.");
        }
        return authentication.getName();
    }
}
