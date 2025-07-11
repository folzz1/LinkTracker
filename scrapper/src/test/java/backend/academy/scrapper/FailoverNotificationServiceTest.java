package backend.academy.scrapper;

import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.FailoverNotificationService;
import backend.academy.scrapper.service.HttpNotificationService;
import backend.academy.scrapper.service.KafkaNotificationService;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class FailoverNotificationServiceTest {

    @Test
    public void testSendFallbackToKafka() {
        HttpNotificationService httpNotificationService = mock(HttpNotificationService.class);
        KafkaNotificationService kafkaNotificationService = mock(KafkaNotificationService.class);
        ScrapperMetricsService metricsService = mock(ScrapperMetricsService.class);

        ScrapperConfig config = new ScrapperConfig(
            "token",
            new ScrapperConfig.StackOverflowCredentials("key", "access"),
            100,
            "http",
            true
        );

        FailoverNotificationService failoverNotificationService =
            new FailoverNotificationService(httpNotificationService, kafkaNotificationService, config, metricsService);

        LinkUpdateRequest request = new LinkUpdateRequest(List.of(123456789L), "https://example.com", "Example");

        doThrow(new RuntimeException("HTTP failure")).when(httpNotificationService).send(any());

        failoverNotificationService.send(request);

        verify(kafkaNotificationService).send(request);
    }
}
