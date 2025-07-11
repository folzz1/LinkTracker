package backend.academy.scrapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@Testcontainers
@Import(TestConfig.class)
public class RateLimitingIntegrationTest {

    @Container
    public static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
        .withDatabaseName(System.getenv().getOrDefault("DB_NAME", "testdb"))
        .withUsername(System.getenv().getOrDefault("DB_USER", "testuser"))
        .withPassword(System.getenv().getOrDefault("DB_PASSWORD", "testpass"))
        .withExposedPorts(Integer.parseInt(System.getenv().getOrDefault("DB_PORT", "5432")));

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("scrapper.github-token", () -> System.getenv("GITHUB_TOKEN"));
        registry.add("scrapper.stackoverflow.key", () -> System.getenv("SO_TOKEN_KEY"));
        registry.add("scrapper.stackoverflow.access-token", () -> System.getenv("SO_ACCESS_TOKEN"));
    }

    @Autowired
    private MockMvc mockMvc;

    @Test
    public void testRateLimiting() throws Exception {
        for (int i = 0; i < 100; i++) {
            mockMvc.perform(get("/updates"))
                .andExpect(status().isOk());
        }
        mockMvc.perform(get("/updates"))
            .andExpect(status().isTooManyRequests());
    }

    @RestController
    static class TestUpdatesController {
        @GetMapping("/updates")
        public String updates() {
            return "ok";
        }
    }
}
