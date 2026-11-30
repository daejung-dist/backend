package shop.daejung.daejungdistbackend.modules.hongge;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import shop.daejung.daejungdistbackend.modules.auth.security.JwtTokenProvider;
import shop.daejung.daejungdistbackend.modules.hongge.domain.Hongge;
import shop.daejung.daejungdistbackend.modules.hongge.repository.HonggeRepository;
import shop.daejung.daejungdistbackend.modules.user.domain.Gender;
import shop.daejung.daejungdistbackend.modules.user.domain.Role;
import shop.daejung.daejungdistbackend.modules.user.domain.User;
import shop.daejung.daejungdistbackend.modules.user.repository.UserRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class AdminHonggeIntegrationTest {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HonggeRepository honggeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private MockMvc mockMvc;
    private User user;
    private Hongge hongge;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        user = userRepository.save(User.builder()
                .email("customer@example.com")
                .password(passwordEncoder.encode("password123"))
                .name("고객")
                .phoneNumber("010-1234-5678")
                .defaultShippingAddress("[06234] 서울 강남구 테헤란로 1")
                .birthDate(LocalDate.of(1995, 1, 20))
                .gender(Gender.MALE)
                .role(Role.USER)
                .build());
        hongge = honggeRepository.save(Hongge.builder()
                .name("가격 테스트 홍게")
                .price(75000L)
                .quantity(10)
                .build());
    }

    @AfterEach
    void cleanUp() {
        honggeRepository.deleteById(hongge.getId());
        userRepository.deleteById(user.getId());
    }

    @Test
    void onlyAdminCanChangePriceOrStock() throws Exception {
        String priceBody = """
                {"name": "가격 테스트 홍게", "price": 1}
                """;
        String stockBody = """
                {"change": 1000}
                """;

        // 로그인하지 않았거나 일반 회원이면 가격·재고를 바꿀 수 없다
        mockMvc.perform(put("/api/v1/admin/hongges/" + hongge.getId())
                        .contentType("application/json")
                        .content(priceBody))
                .andExpect(status().isUnauthorized());
        String userToken = "Bearer " + jwtTokenProvider.generateAccessToken(user);
        mockMvc.perform(put("/api/v1/admin/hongges/" + hongge.getId())
                        .header("Authorization", userToken)
                        .contentType("application/json")
                        .content(priceBody))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/hongges/" + hongge.getId() + "/stock")
                        .header("Authorization", userToken)
                        .contentType("application/json")
                        .content(stockBody))
                .andExpect(status().isForbidden());

        Hongge unchanged = honggeRepository.findById(hongge.getId()).orElseThrow();
        assertThat(unchanged.getPrice()).isEqualTo(75000L);
        assertThat(unchanged.getQuantity()).isEqualTo(10);
    }
}
