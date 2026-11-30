package shop.daejung.daejungdistbackend.modules.order.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

// 입금 계좌가 바뀌어도 코드 배포 없이 env만 고치면 되도록 설정으로 뺀다
@ConfigurationProperties(prefix = "app.order.deposit-account")
public record DepositAccount(
        String bankName,
        String accountNumber,
        String accountHolder
) {
}
