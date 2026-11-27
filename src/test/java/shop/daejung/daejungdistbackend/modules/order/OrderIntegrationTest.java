package shop.daejung.daejungdistbackend.modules.order;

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
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.repository.OrderRepository;
import shop.daejung.daejungdistbackend.modules.user.domain.Gender;
import shop.daejung.daejungdistbackend.modules.user.domain.Role;
import shop.daejung.daejungdistbackend.modules.user.domain.User;
import shop.daejung.daejungdistbackend.modules.user.repository.UserRepository;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
class OrderIntegrationTest {
    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HonggeRepository honggeRepository;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtTokenProvider jwtTokenProvider;

    private MockMvc mockMvc;
    private User user;
    private Hongge hongge;

    @BeforeEach
    void setUp() {
        cleanUp();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        user = userRepository.save(User.builder()
                .email("buyer@example.com")
                .password(passwordEncoder.encode("password123"))
                .name("구매자")
                .phoneNumber("010-1234-5678")
                .defaultShippingAddress("[06234] 서울 강남구 테헤란로 1")
                .birthDate(LocalDate.of(1995, 1, 20))
                .gender(Gender.MALE)
                .role(Role.USER)
                .build());
        hongge = honggeRepository.save(Hongge.builder()
                .name("주문 테스트 홍게")
                .price(75000L)
                .quantity(10)
                .build());
    }

    @AfterEach
    void cleanUp() {
        orderRepository.deleteAll();
        if (hongge != null) {
            honggeRepository.deleteById(hongge.getId());
        }
        userRepository.deleteAll();
    }

    @Test
    void orderAmountIsCalculatedFromProductPriceNotRequest() throws Exception {
        // 요청에 가격·총액을 끼워 넣어도 무시되고 DB 가격으로만 계산돼야 한다
        String body = """
                {
                  "items": [{"honggeId": %d, "quantity": 2, "unitPrice": 1}],
                  "totalAmount": 1,
                  "shipping": {
                    "recipientName": "받는사람",
                    "recipientPhone": "010-1111-2222",
                    "zonecode": "06234",
                    "address": "서울 강남구 테헤란로 1"
                  },
                  "depositorName": "구매자"
                }
                """.formatted(hongge.getId());

        mockMvc.perform(post("/api/v1/orders")
                        .header("Authorization", "Bearer " + jwtTokenProvider.generateAccessToken(user))
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(150000));

        Order order = orderRepository.findAll().get(0);
        assertThat(order.getItemsAmount()).isEqualTo(150000L);
        assertThat(order.getTotalAmount()).isEqualTo(150000L);
        // 재고는 입금 확인 때 빠지므로 주문만으로는 줄지 않는다
        assertThat(honggeRepository.findById(hongge.getId()).orElseThrow().getQuantity()).isEqualTo(10);
    }
}
