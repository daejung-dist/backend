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
import shop.daejung.daejungdistbackend.modules.order.domain.ShippingInfo;
import shop.daejung.daejungdistbackend.modules.order.dto.CreateOrderRequest;
import shop.daejung.daejungdistbackend.modules.order.dto.CreateOrderResponse;
import shop.daejung.daejungdistbackend.modules.order.repository.OrderRepository;
import shop.daejung.daejungdistbackend.modules.user.domain.User;
import shop.daejung.daejungdistbackend.modules.user.service.UserService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrderService {
    // 상단 배너의 "전상품 무료배송" 정책을 따른다
    private static final long SHIPPING_FEE = 0L;
    private static final int MAX_ORDER_NUMBER_ATTEMPTS = 5;

    private final OrderRepository orderRepository;
    private final OrderNumberGenerator orderNumberGenerator;
    private final HonggeService honggeService;
    private final UserService userService;
    private final DepositAccount depositAccount;

//    주문 생성
    @Transactional
    public CreateOrderResponse createOrder(String email, CreateOrderRequest request) {
        User user = userService.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증된 사용자를 찾을 수 없습니다."));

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
