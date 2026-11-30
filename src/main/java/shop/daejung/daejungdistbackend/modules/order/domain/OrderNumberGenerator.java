package shop.daejung.daejungdistbackend.modules.order.domain;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Component
public class OrderNumberGenerator {
    // 전화로 주문번호를 불러줄 때 헷갈리지 않게 0·O, 1·I·L은 뺀다
    private static final char[] ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ".toCharArray();
    private static final int RANDOM_LENGTH = 8;
    private static final ZoneId SERVICE_ZONE = ZoneId.of("Asia/Seoul");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");

    // 주문번호를 알면 주문을 짐작할 수 있으므로 예측할 수 없는 SecureRandom을 쓴다
    private final SecureRandom secureRandom = new SecureRandom();

    // 예: 20261127-K7Q2M9XA
    public String generate() {
        StringBuilder builder = new StringBuilder(LocalDate.now(SERVICE_ZONE).format(DATE_FORMAT)).append('-');
        for (int i = 0; i < RANDOM_LENGTH; i++) {
            builder.append(ALPHABET[secureRandom.nextInt(ALPHABET.length)]);
        }
        return builder.toString();
    }
}
