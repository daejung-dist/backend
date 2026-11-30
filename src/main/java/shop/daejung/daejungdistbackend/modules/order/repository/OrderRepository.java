package shop.daejung.daejungdistbackend.modules.order.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByOrderNumber(String orderNumber);

    // 남의 주문은 없는 주문과 똑같이 보이도록 회원 ID까지 조건으로 건다
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    // 목록에서 주문마다 상품을 따로 조회하지 않도록 한 번에 가져온다
    @EntityGraph(attributePaths = "items")
    List<Order> findAllByUserIdOrderByOrderedAtDesc(Long userId);

    boolean existsByOrderNumber(String orderNumber);

    boolean existsByUserIdAndStatusIn(Long userId, Collection<OrderStatus> statuses);
}
