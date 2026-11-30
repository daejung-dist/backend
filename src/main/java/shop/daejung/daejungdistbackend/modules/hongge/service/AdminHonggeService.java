package shop.daejung.daejungdistbackend.modules.hongge.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import shop.daejung.daejungdistbackend.modules.hongge.dto.AdjustStockRequest;
import shop.daejung.daejungdistbackend.modules.hongge.dto.HonggeResponse;
import shop.daejung.daejungdistbackend.modules.hongge.dto.UpdateHonggeRequest;
import shop.daejung.daejungdistbackend.modules.hongge.repository.HonggeRepository;

// 관리자 전용. 권한은 SecurityConfig의 /api/v1/admin/** ADMIN 규칙으로 막는다
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminHonggeService {
    private final HonggeRepository honggeRepository;
    private final HonggeService honggeService;

    // 이미 들어온 주문은 주문 당시 가격을 복사해 두었으므로 가격을 바꿔도 영향이 없다
    @Transactional
    public HonggeResponse updateInfo(String adminEmail, Long id, UpdateHonggeRequest request) {
        String description = request.description() == null || request.description().isBlank()
                ? null
                : request.description().trim();
        if (honggeRepository.updateInfo(id, request.name().trim(), request.price(), description) == 0) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "상품을 찾을 수 없습니다.");
        }
        log.info("관리자 상품 수정: honggeId={}, price={}, admin={}", id, request.price(), adminEmail);
        return honggeService.getHongge(id);
    }

    // 차감할 재고가 모자라면 409로 실패하고 아무것도 바꾸지 않는다
    @Transactional
    public HonggeResponse adjustStock(String adminEmail, Long id, AdjustStockRequest request) {
        int change = request.change();
        if (change == 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "변경할 수량을 입력해 주세요.");
        }
        if (change > 0) {
            honggeService.increaseStock(id, change);
        } else {
            honggeService.decreaseStock(id, -change);
        }
        log.info("관리자 재고 조정: honggeId={}, change={}, admin={}", id, change, adminEmail);
        return honggeService.getHongge(id);
    }
}
