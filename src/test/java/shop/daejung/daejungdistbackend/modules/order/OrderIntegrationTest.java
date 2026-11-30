package shop.daejung.daejungdistbackend.modules.order;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import shop.daejung.daejungdistbackend.modules.auth.security.JwtTokenProvider;
import shop.daejung.daejungdistbackend.modules.hongge.domain.Hongge;
import shop.daejung.daejungdistbackend.modules.hongge.repository.HonggeRepository;
import shop.daejung.daejungdistbackend.modules.hongge.service.HonggeService;
import shop.daejung.daejungdistbackend.modules.order.domain.Order;
import shop.daejung.daejungdistbackend.modules.order.domain.OrderStatus;
import shop.daejung.daejungdistbackend.modules.order.repository.OrderRepository;
import shop.daejung.daejungdistbackend.modules.user.domain.Gender;
import shop.daejung.daejungdistbackend.modules.user.domain.Role;
import shop.daejung.daejungdistbackend.modules.user.domain.User;
import shop.daejung.daejungdistbackend.modules.user.repository.UserRepository;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Date;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

    @Autowired
    private HonggeService honggeService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Value("${jwt.secret}")
    private String jwtSecret;

    private MockMvc mockMvc;
    private User user;
    private Hongge hongge;

    @BeforeEach
    void setUp() {
        cleanUp();
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
        user = saveUser("buyer@example.com");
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

    @Test
    void otherUsersOrderCannotBeViewedOrCanceled() throws Exception {
        String orderNumber = createOrder();
        String otherToken = jwtTokenProvider.generateAccessToken(saveUser("other@example.com"));

        // 남의 주문은 403이 아니라 404로 응답해 주문이 있는지조차 알 수 없게 한다
        mockMvc.perform(get("/api/v1/orders/" + orderNumber)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());
        mockMvc.perform(post("/api/v1/orders/" + orderNumber + "/cancel")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        assertThat(orderRepository.findByOrderNumber(orderNumber).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING_DEPOSIT);
    }

    @Test
    void paidOrderCancelEncryptsRefundAccountAndRestoresStock() throws Exception {
        String orderNumber = createOrder();
        // 관리자 입금 확인을 흉내 낸다: 상태를 바꾸고 재고를 뺀다
        Order order = orderRepository.findByOrderNumber(orderNumber).orElseThrow();
        order.confirmDeposit(LocalDateTime.now());
        orderRepository.save(order);
        honggeService.decreaseStock(hongge.getId(), 2);

        mockMvc.perform(post("/api/v1/orders/" + orderNumber + "/cancel")
                        .header("Authorization", "Bearer " + jwtTokenProvider.generateAccessToken(user))
                        .contentType("application/json")
                        .content("""
                                {"refundAccount": {"bankName": "TEST BANK", "accountNumber": "110-123-456789", "accountHolder": "BUYER"}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELED"))
                .andExpect(jsonPath("$.refundAccount.maskedAccountNumber").value("***-***-**6789"));

        // DB에는 계좌번호가 평문으로 남지 않아야 한다
        String stored = jdbcTemplate.queryForObject(
                "select refund_account_number from orders where order_number = ?", String.class, orderNumber);
        assertThat(stored).isNotBlank().doesNotContain("123456789").doesNotContain("110-123");
        assertThat(orderRepository.findByOrderNumber(orderNumber).orElseThrow().getRefundAccount().getAccountNumber())
                .isEqualTo("110-123-456789");
        assertThat(honggeRepository.findById(hongge.getId()).orElseThrow().getQuantity()).isEqualTo(10);
    }

    @Test
    void customerCannotUseAdminOrderApi() throws Exception {
        String orderNumber = createOrder();
        String userToken = jwtTokenProvider.generateAccessToken(user);

        // 일반 회원이 관리자 API로 남의 주문 목록·계좌를 보거나 자기 주문을 입금 확인 처리하면 안 된다
        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/admin/orders/" + orderNumber + "/confirm-deposit")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        assertThat(orderRepository.findByOrderNumber(orderNumber).orElseThrow().getStatus())
                .isEqualTo(OrderStatus.PENDING_DEPOSIT);
        assertThat(honggeRepository.findById(hongge.getId()).orElseThrow().getQuantity()).isEqualTo(10);
    }

    @Test
    void forgedAdminRoleInTokenIsNotTrusted() throws Exception {
        // 1) 토큰 내용의 role만 ADMIN으로 고치고 서명은 그대로 두면 서명 검증에서 걸려 인증 자체가 안 된다
        String[] parts = jwtTokenProvider.generateAccessToken(user).split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace("\"role\":\"USER\"", "\"role\":\"ADMIN\"");
        assertThat(payload).contains("\"role\":\"ADMIN\"");
        String tampered = parts[0] + "." + Base64.getUrlEncoder().withoutPadding()
                .encodeToString(payload.getBytes(StandardCharsets.UTF_8)) + "." + parts[2];

        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", "Bearer " + tampered))
                .andExpect(status().isUnauthorized());

        // 2) 서명 키가 새어 role=ADMIN으로 제대로 서명해도, 권한은 DB의 회원 역할로 정하므로 막힌다
        String signedWithAdminRole = Jwts.builder()
                .subject(user.getEmail())
                .claim("userId", user.getId())
                .claim("role", "ADMIN")
                .claim("tokenType", "ACCESS")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 60_000))
                .signWith(Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)))
                .compact();

        mockMvc.perform(get("/api/v1/admin/orders")
                        .header("Authorization", "Bearer " + signedWithAdminRole))
                .andExpect(status().isForbidden());
    }

    private String createOrder() throws Exception {
        String body = """
                {
                  "items": [{"honggeId": %d, "quantity": 2}],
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
                .andExpect(status().isCreated());
        return orderRepository.findAll().get(0).getOrderNumber();
    }

    private User saveUser(String email) {
        return userRepository.save(User.builder()
                .email(email)
                .password(passwordEncoder.encode("password123"))
                .name("구매자")
                .phoneNumber("010-1234-5678")
                .defaultShippingAddress("[06234] 서울 강남구 테헤란로 1")
                .birthDate(LocalDate.of(1995, 1, 20))
                .gender(Gender.MALE)
                .role(Role.USER)
                .build());
    }
}
