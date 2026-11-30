package shop.daejung.daejungdistbackend.modules.order.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import shop.daejung.daejungdistbackend.global.crypto.EncryptedStringConverter;

// 무통장입금은 자동 환불이 안 돼서, 입금 확인 뒤 취소하면 관리자가 이 계좌로 직접 돌려준다
@Embeddable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class RefundAccount {
    @Column(name = "refund_bank_name", length = 30)
    private String bankName;

    // 계좌번호는 암호화해서 저장한다. 암호문은 IV와 인증 태그가 붙고 Base64로 늘어나 평문보다 길다
    @Convert(converter = EncryptedStringConverter.class)
    @Column(name = "refund_account_number")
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
