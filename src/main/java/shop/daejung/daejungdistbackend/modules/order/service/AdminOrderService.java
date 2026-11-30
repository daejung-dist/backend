package shop.daejung.daejungdistbackend.modules.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import shop.daejung.daejungdistbackend.modules.hongge.service.HonggeService;
import shop.daejung.daejungdistbackend.modules.order.config.DepositAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;
import shop.daejung.daejungdistbackend.modules.order.dto.AdminOrderDetailResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.AdminOrderPageResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.AdminOrderSummaryResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.ShipOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.repository.OrderRepository;
import shop.daejung.daejungdistbackend.modules.user.service.UserService;

import java.time.LocalDateTime;

// 관리자 전용. 권한은 SecurityConfig의 /api/v1/admin/** ADMIN 규칙으로 막는다
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminOrderService {
    private final OrderRepository orderRepository;
    private final HonggeService honggeService;
    private final UserService userService;
    private final DepositAccount depositAccount;

//    조회
    public AdminOrderPageResponse getOrders(int page, int size, OrderStatus status, String keyword) {
        Pageable pageable = PageRequest.of(page - 1, size, Sort.by(Sort.Direction.DESC, "orderedAt"));
        return AdminOrderPageResponse.from(
                orderRepository.search(status, toLikeKeyword(keyword), pageable).map(AdminOrderSummaryResponse::from));
    }

    public AdminOrderDetailResponse getOrder(String orderNumber) {
        return toDetail(findOrder(orderNumber));
    }

//    상태 변경
    // 통장 입금을 확인한 순간 재고를 뺀다. 한 상품이라도 모자라면 전부 롤백되고 주문은 입금 대기로 남는다
    @Transactional
    public AdminOrderDetailResponse confirmDeposit(String adminEmail, String orderNumber) {
        Order order = findOrder(orderNumber);
        order.confirmDeposit(LocalDateTime.now());
        order.getItemsInStockLockOrder().forEach(item -> honggeService.decreaseStock(item.getHonggeId(), item.getQuantity()));
        logAction(adminEmail, "입금 확인", order);
        return toDetail(order);
    }

    @Transactional
    public AdminOrderDetailResponse startPreparing(String adminEmail, String orderNumber) {
        Order order = findOrder(orderNumber);
        order.startPreparing();
        logAction(adminEmail, "상품 준비", order);
        return toDetail(order);
    }

    @Transactional
    public AdminOrderDetailResponse ship(String adminEmail, String orderNumber, ShipOrderRequest request) {
        Order order = findOrder(orderNumber);
        order.ship(request.courier().trim(), request.trackingNumber(), LocalDateTime.now());
        logAction(adminEmail, "배송 시작", order);
        return toDetail(order);
    }

    @Transactional
    public AdminOrderDetailResponse deliver(String adminEmail, String orderNumber) {
        Order order = findOrder(orderNumber);
        order.deliver(LocalDateTime.now());
        logAction(adminEmail, "배송 완료", order);
        return toDetail(order);
    }

    // 품절 등으로 판매자가 취소한다. 입금 확인 뒤라면 환불은 관리자가 고객에게 연락해 따로 처리한다
    @Transactional
    public AdminOrderDetailResponse cancel(String adminEmail, String orderNumber) {
        Order order = findOrder(orderNumber);
        boolean stockDeducted = order.isStockDeducted();
        order.cancelByAdmin(LocalDateTime.now());
        if (stockDeducted) {
            order.getItemsInStockLockOrder().forEach(item -> honggeService.restoreStock(item.getHonggeId(), item.getQuantity()));
        }
        logAction(adminEmail, "관리자 취소", order);
        return toDetail(order);
    }

    private Order findOrder(String orderNumber) {
        return orderRepository.findByOrderNumber(orderNumber)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."));
    }

    private AdminOrderDetailResponse toDetail(Order order) {
        return AdminOrderDetailResponse.of(order, depositAccount, userService.findById(order.getUserId()).orElse(null));
    }

    // 돈과 재고가 걸린 처리라 누가 언제 했는지 남긴다. 개인정보는 남기지 않는다
    private void logAction(String adminEmail, String action, Order order) {
        log.info("관리자 주문 처리: action={}, orderNumber={}, admin={}", action, order.getOrderNumber(), adminEmail);
    }

    // 검색어의 %, _가 와일드카드로 동작해 의도치 않게 넓게 검색되지 않도록 이스케이프한다
    private String toLikeKeyword(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return null;
        }
        return keyword.trim()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
    }
}
