package shop.daejung.daejungdistbackend.modules.order.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

// 입금 기한(주문 후 3일)이 지난 입금 대기 주문을 주기적으로 취소한다.
// 테스트처럼 원하지 않는 곳에서는 app.order.deposit-expiration.enabled=false로 끈다
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.order.deposit-expiration.enabled", havingValue = "true", matchIfMissing = true)
public class DepositExpirationScheduler {
    private final DepositExpirationService depositExpirationService;

    @Scheduled(cron = "${app.order.deposit-expiration.cron:0 */10 * * * *}")
    public void expireOverdueOrders() {
        LocalDateTime now = LocalDateTime.now();
        int expired = 0;

        for (Long orderId : depositExpirationService.findExpiredOrderIds(now)) {
            try {
                if (depositExpirationService.expire(orderId, now).isPresent()) {
                    expired++;
                }
            } catch (ObjectOptimisticLockingFailureException e) {
                // 같은 순간 관리자가 입금 확인을 했다. 그쪽이 반영됐으므로 건너뛴다
                log.info("입금 기한 만료 취소 건너뜀(동시 처리): orderId={}", orderId);
            } catch (RuntimeException e) {
                // 한 주문의 문제로 나머지 주문 처리가 멈추지 않게 기록만 하고 넘어간다
                log.error("입금 기한 만료 취소 실패: orderId={}", orderId, e);
            }
        }

        if (expired > 0) {
            log.info("입금 기한 만료 주문 취소: count={}", expired);
        }
    }
}
