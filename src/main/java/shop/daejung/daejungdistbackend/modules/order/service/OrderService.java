package shop.daejung.daejungdistbackend.modules.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import shop.daejung.daejungdistbackend.modules.hongge.domain.Hongge;
import shop.daejung.daejungdistbackend.modules.hongge.service.HonggeService;
import shop.daejung.daejungdistbackend.modules.order.config.DepositAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderItem;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderNumberGenerator;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;
import shop.daejung.daejungdistbackend.modules.order.domain.RefundAccount;
import shop.daejung.daejungdistbackend.modules.order.domain.ShippingInfo;
import shop.daejung.daejungdistbackend.modules.order.dto.CancelOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.dto.CreateOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.dto.CreateOrderResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.OrderDetailResponse;
import shop.daejung.daejungdistbackend.modules.order.dto.OrderSummaryResponse;
import shop.daejung.daejungdistbackend.modules.order.repository.OrderRepository;
import shop.daejung.daejungdistbackend.modules.user.domain.User;
import shop.daejung.daejungdistbackend.modules.user.service.UserService;

import java.time.LocalDateTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {
    // 상단 배너의 "전상품 무료배송" 정책을 따른다
    private static final long SHIPPING_FEE = 0L;
    private static final int MAX_ORDER_NUMBER_ATTEMPTS = 5;
    // 아직 끝나지 않은 주문. 이런 주문이 있으면 입금 확인·배송·환불 연락이 필요하므로 탈퇴를 막는다
    private static final Set<OrderStatus> IN_PROGRESS_STATUSES = EnumSet.of(
            OrderStatus.PENDING_DEPOSIT, OrderStatus.PAID, OrderStatus.PREPARING, OrderStatus.SHIPPING);

    private final OrderRepository orderRepository;
    private final OrderNumberGenerator orderNumberGenerator;
    private final HonggeService honggeService;
    private final UserService userService;
    private final DepositAccount depositAccount;

//    주문 생성
    @Transactional
    public CreateOrderResponse createOrder(String email, CreateOrderRequest request) {
        User user = getAuthenticatedUser(email);

        List<OrderItem> items = buildItems(request.items());

        Order order = orderRepository.save(Order.builder()
                .orderNumber(generateOrderNumber())
                .userId(user.getId())
                .items(items)
                .shippingFee(SHIPPING_FEE)
                .shippingInfo(toShippingInfo(request.shipping()))
                .depositorName(request.depositorName().trim())
                .orderedAt(LocalDateTime.now())
                .build());

        return CreateOrderResponse.of(order, depositAccount);
    }

//    내 주문 조회
    public List<OrderSummaryResponse> getMyOrders(String email) {
        User user = getAuthenticatedUser(email);
        return orderRepository.findAllByUserIdOrderByOrderedAtDesc(user.getId()).stream()
                .map(OrderSummaryResponse::from)
                .toList();
    }

    public OrderDetailResponse getMyOrder(String email, String orderNumber) {
        User user = getAuthenticatedUser(email);
        return OrderDetailResponse.of(findMyOrder(user, orderNumber), depositAccount);
    }

//    고객 취소
    @Transactional
    public OrderDetailResponse cancelMyOrder(String email, String orderNumber, CancelOrderRequest request) {
        User user = getAuthenticatedUser(email);
        Order order = findMyOrder(user, orderNumber);

        // 상태가 바뀌기 전에 확인해야 입금 확인 때 빼 둔 재고가 있는지 알 수 있다
        boolean stockDeducted = order.isStockDeducted();
        order.cancelByCustomer(toRefundAccount(request), LocalDateTime.now());

        if (stockDeducted) {
            order.getItemsInStockLockOrder().forEach(item -> honggeService.restoreStock(item.getHonggeId(), item.getQuantity()));
        }
        return OrderDetailResponse.of(order, depositAccount);
    }

    public boolean hasInProgressOrder(Long userId) {
        return orderRepository.existsByUserIdAndStatusIn(userId, IN_PROGRESS_STATUSES);
    }

    private User getAuthenticatedUser(String email) {
        return userService.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증된 사용자를 찾을 수 없습니다."));
    }

    // 남의 주문이면 존재 여부도 알려주지 않도록 403 대신 404로 응답한다
    private Order findMyOrder(User user, String orderNumber) {
        return orderRepository.findByOrderNumberAndUserId(orderNumber, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "주문을 찾을 수 없습니다."));
    }

    private RefundAccount toRefundAccount(CancelOrderRequest request) {
        if (request == null || request.refundAccount() == null) {
            return null;
        }
        CancelOrderRequest.RefundAccountRequest account = request.refundAccount();
        return RefundAccount.builder()
                .bankName(account.bankName().trim())
                .accountNumber(account.accountNumber())
                .accountHolder(account.accountHolder().trim())
                .build();
    }

    // 금액은 요청이 아니라 DB의 현재 가격으로 정하고, 주문 당시 이름·가격을 함께 복사해 둔다
    private List<OrderItem> buildItems(List<CreateOrderRequest.Item> requestItems) {
        Map<Long, Integer> quantities = requestItems.stream()
                .collect(Collectors.toMap(
                        CreateOrderRequest.Item::honggeId,
                        CreateOrderRequest.Item::quantity,
                        (first, second) -> {
                            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "같은 상품이 중복으로 담겼습니다.");
                        }
                ));

        Map<Long, Hongge> hongges = honggeService.getHonggesForOrder(quantities.keySet()).stream()
                .collect(Collectors.toMap(Hongge::getId, Function.identity()));

        return requestItems.stream()
                .map(item -> {
                    Hongge hongge = hongges.get(item.honggeId());
                    // 재고는 입금 확인 때 빼지만, 이미 모자라면 입금받고 환불하는 일이 없도록 주문부터 막는다
                    if (hongge.getQuantity() < item.quantity()) {
                        throw new ResponseStatusException(HttpStatus.CONFLICT, "재고가 부족합니다.");
                    }
                    return OrderItem.builder()
                            .honggeId(hongge.getId())
                            .honggeName(hongge.getName())
                            .unitPrice(hongge.getPrice())
                            .quantity(item.quantity())
                            .build();
                })
                .toList();
    }

    private ShippingInfo toShippingInfo(CreateOrderRequest.Shipping shipping) {
        return ShippingInfo.builder()
                .recipientName(shipping.recipientName().trim())
                .recipientPhone(shipping.recipientPhone().trim())
                .zonecode(shipping.zonecode())
                .address(shipping.address().trim())
                .detailAddress(trimToNull(shipping.detailAddress()))
                .deliveryMemo(trimToNull(shipping.deliveryMemo()))
                .build();
    }

    // 무작위 번호가 겹칠 확률은 매우 낮지만, 겹치면 다시 뽑는다. 동시에 같은 번호가 나와도 DB 유니크 키가 막는다
    private String generateOrderNumber() {
        for (int i = 0; i < MAX_ORDER_NUMBER_ATTEMPTS; i++) {
            String orderNumber = orderNumberGenerator.generate();
            if (!orderRepository.existsByOrderNumber(orderNumber)) {
                return orderNumber;
            }
        }
        throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "주문번호를 만들지 못했습니다.");
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
