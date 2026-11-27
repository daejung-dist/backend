package shop.daejung.daejungdistbackend.modules.order.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;

import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);

    // 남의 주문은 없는 주문과 똑같이 보이도록 회원 ID까지 조건으로 건다
    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    boolean existsByOrderNumber(String orderNumber);
}
