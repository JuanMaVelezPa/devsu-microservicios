package dev.jotaeme.eventbank.account;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@Import(PostgresTestConfiguration.class)
@ActiveProfiles("test")
class AccountServiceApplicationTests {

    @Test
    void contextLoads() {
    }
}
