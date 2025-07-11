package backend.academy.scrapper;

import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.HttpNotificationService;
import com.github.tomakehurst.wiremock.client.WireMock;
import com.github.tomakehurst.wiremock.WireMockServer;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
@Import(TestConfig.class)
public class RetryTest {

    @Container
    public static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
        .withDatabaseName("testdb")
        .withUsername("testuser")
        .withPassword("testpass");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
        registry.add("scrapper.github-token", () -> "test-token");
        registry.add("scrapper.stackoverflow.key", () -> "test-key");
        registry.add("scrapper.stackoverflow.access-token", () -> "test-access-token");
        registry.add("scrapper.bot-base-url", () -> "http://localhost:8089");
        registry.add("scrapper.message-transport", () -> "http");
    }

    private WireMockServer wireMockServer;

    @Autowired
    private HttpNotificationService httpNotificationService;

    @BeforeEach
    void setup() {
        wireMockServer = new WireMockServer(8089);
        wireMockServer.start();
        WireMock.configureFor("localhost", 8089);
    }

    @AfterEach
    void teardown() {
        wireMockServer.stop();
    }

    @Test
    public void testSingleRequestOn5xx() {
        stubFor(post(urlEqualTo("/notifications"))
            .willReturn(aResponse().withStatus(500)));

        LinkUpdateRequest request = new LinkUpdateRequest(List.of(1L), "url", "details");

        assertThatThrownBy(() -> httpNotificationService.send(request))
            .isInstanceOf(Exception.class);

        verify(1, postRequestedFor(urlEqualTo("/notifications")));
    }

    @Test
    public void testNoRetryOn4xx() {
        stubFor(post(urlEqualTo("/notifications"))
            .willReturn(aResponse().withStatus(400)));

        LinkUpdateRequest request = new LinkUpdateRequest(List.of(1L), "url", "details");

        assertThatThrownBy(() -> httpNotificationService.send(request))
            .isInstanceOf(Exception.class);

        verify(1, postRequestedFor(urlEqualTo("/notifications")));
    }
}
