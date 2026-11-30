package shop.daejung.daejungdistbackend.modules.order.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByOrderNumber(String orderNumber);

    // 남의 주문은 없는 주문과 똑같이 보이도록 회원 ID까지 조건으로 건다
    @EntityGraph(attributePaths = "items")
    Optional<Order> findByOrderNumberAndUserId(String orderNumber, Long userId);

    // 목록에서 주문마다 상품을 따로 조회하지 않도록 한 번에 가져온다
    @EntityGraph(attributePaths = "items")
    List<Order> findAllByUserIdOrderByOrderedAtDesc(Long userId);

    // 관리자 목록. 상태와 검색어는 없으면 조건에서 빠진다. 검색어의 %, _는 서비스에서 ! 로 이스케이프해 넘긴다(MySQL은 '\'를 문자열 이스케이프로 해석해 쓰지 않는다)
    @Query("""
            select o from Order o
            where (:status is null or o.status = :status)
              and (:keyword is null
                   or o.orderNumber like concat('%', :keyword, '%') escape '!'
                   or o.depositorName like concat('%', :keyword, '%') escape '!'
                   or o.shippingInfo.recipientName like concat('%', :keyword, '%') escape '!')
            """)
    Page<Order> search(@Param("status") OrderStatus status, @Param("keyword") String keyword, Pageable pageable);

    // 입금 기한이 지난 입금 대기 주문의 ID. 한 번에 너무 많이 잡지 않도록 개수를 제한해 가져온다
    @Query("""
            select o.id from Order o
            where o.status = :status and o.depositDeadline < :now
            order by o.depositDeadline
            """)
    List<Long> findIdsByStatusAndDepositDeadlineBefore(
            @Param("status") OrderStatus status, @Param("now") LocalDateTime now, Pageable pageable);

    boolean existsByOrderNumber(String orderNumber);

    boolean existsByUserIdAndStatusIn(Long userId, Collection<OrderStatus> statuses);
}
