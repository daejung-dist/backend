package shop.daejung.daejungdistbackend.modules.order.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(DepositAccount.class)
public class OrderConfig {
}
