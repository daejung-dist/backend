package shop.daejung.daejungdistbackend.modules.hongge.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import shop.daejung.daejungdistbackend.modules.hongge.domain.Hongge;
import shop.daejung.daejungdistbackend.modules.hongge.repository.HonggeRepository;

@Configuration
public class HonggeDataInitializer {
    @Bean
    public CommandLineRunner initHongge(HonggeRepository honggeRepository) {
        return args -> {
            // 상품 테이블이 비어 있을 때만 넣는 기본 상품. 가격은 자숙 홍게 3kg 산지직송 시세(프리미엄 3만 원대 중후반, 실속 2만 원대 중반) 기준이다
            if (honggeRepository.count() == 0) {
                honggeRepository.save(Hongge.builder()
                        .name("대정 특급 홍게")
                        .price(39900L)
                        .quantity(10)
                        .description("살이 꽉 찬 프리미엄급 홍게로 선물용으로 좋은 구성입니다.")
                        .thumbnailUrl("https://api.daejung.shop/images/hongge/premium_crab.jpg")
                        .build());
                honggeRepository.save(Hongge.builder()
                        .name("대정 실속형 홍게")
                        .price(24900L)
                        .quantity(20)
                        .description("가성비 좋은 실속 구성으로 가정용 식사에 잘 어울립니다.")
                        .thumbnailUrl("https://api.daejung.shop/images/hongge/economic_crab.jpg")
                        .build());
            }
        };
    }
}
