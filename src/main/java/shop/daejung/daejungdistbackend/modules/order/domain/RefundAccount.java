package shop.daejung.daejungdistbackend.modules.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

// 무통장입금은 자동 환불이 안 돼서, 입금 확인 뒤 취소하면 관리자가 이 계좌로 직접 돌려준다
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefundAccount {
    @Column(name = "refund_bank_name", length = 30)
    private String bankName;

    @Column(name = "refund_account_number", length = 30)
    private String accountNumber;

    @Column(name = "refund_account_holder", length = 50)
    private String accountHolder;

    @Builder
    private RefundAccount(String bankName, String accountNumber, String accountHolder) {
        this.bankName = bankName;
        this.accountNumber = accountNumber;
        this.accountHolder = accountHolder;
    }
}
