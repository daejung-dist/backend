package shop.daejung.daejungdistbackend.modules.hongge.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import shop.daejung.daejungdistbackend.modules.hongge.dto.AdjustStockRequest;
import shop.daejung.daejungdistbackend.modules.hongge.dto.HonggeResponse;
import shop.daejung.daejungdistbackend.modules.hongge.dto.UpdateHonggeRequest;
import shop.daejung.daejungdistbackend.modules.hongge.service.AdminHonggeService;

// /api/v1/hongges/** 는 누구나 접근할 수 있는 경로라, 수정 API는 반드시 /api/v1/admin 아래에 둔다
@RestController
@RequestMapping("/api/v1/admin/hongges")
@RequiredArgsConstructor
public class AdminHonggeController {
    private final AdminHonggeService adminHonggeService;

    @PutMapping("/{id}")
    public HonggeResponse updateInfo(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody @Valid UpdateHonggeRequest request
    ) {
        return adminHonggeService.updateInfo(extractAuthenticatedEmail(authentication), id, request);
    }

    @PostMapping("/{id}/stock")
    public HonggeResponse adjustStock(
            Authentication authentication,
            @PathVariable Long id,
            @RequestBody @Valid AdjustStockRequest request
    ) {
        return adminHonggeService.adjustStock(extractAuthenticatedEmail(authentication), id, request);
    }

    private String extractAuthenticatedEmail(Authentication authentication) {
        if (authentication == null || authentication.getName() == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "인증 정보가 없습니다.");
        }
        return authentication.getName();
    }
}
