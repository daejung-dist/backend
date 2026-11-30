package shop.daejung.daejungdistbackend.modules.order.service;

import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;
import shop.daejung.daejungdistbackend.modules.order.repository.OrderRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepositExpirationService {
    // 한 번 실행에서 처리할 최대 주문 수. 남은 주문은 다음 실행에서 처리한다
    static final int BATCH_SIZE = 100;

    private final OrderRepository orderRepository;

    public List<Long> findExpiredOrderIds(LocalDateTime now) {
        return orderRepository.findIdsByStatusAndDepositDeadlineBefore(
                OrderStatus.PENDING_DEPOSIT, now, PageRequest.of(0, BATCH_SIZE));
    }

    // 주문 하나씩 따로 트랜잭션을 연다. 한 주문이 실패해도 나머지는 그대로 취소된다
    @Transactional
    public Optional<String> expire(Long orderId, LocalDateTime now) {
        Order order = orderRepository.findById(orderId).orElse(null);
        // 목록을 뽑은 뒤 그 사이 관리자가 입금 확인했거나 고객이 취소했으면 건너뛴다
        if (order == null || order.getStatus() != OrderStatus.PENDING_DEPOSIT) {
            return Optional.empty();
        }
        order.expireDeposit(now);
        return Optional.of(order.getOrderNumber());
    }
}
