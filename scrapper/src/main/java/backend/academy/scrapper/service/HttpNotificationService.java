package backend.academy.scrapper.service;

import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
@RequiredArgsConstructor
public class HttpNotificationService implements NotificationService {
    private final RestTemplate restTemplate;
    private final KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate;
    private final ScrapperMetricsService metricsService;

    @Value("${scrapper.bot-base-url}")
    private String botBaseUrl;

    @Value("${kafka.topics.updates}")
    private String topic;

    @Override
    @Retry(name = "httpRetry", fallbackMethod = "fallbackSend")
    @CircuitBreaker(name = "httpCircuitBreaker", fallbackMethod = "fallbackSend")
    public void send(LinkUpdateRequest request) {
        long startTime = System.currentTimeMillis();
        try {
            restTemplate.postForEntity(botBaseUrl + "/notifications", request, Void.class);
            metricsService.incrementHttpNotification(true);
        } catch (Exception e) {
            metricsService.incrementHttpNotification(false);
            throw e;
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }

    public void fallbackSend(LinkUpdateRequest request, Throwable t) {
        long startTime = System.currentTimeMillis();
        try {
            kafkaTemplate.send(topic, request);
            metricsService.incrementKafkaNotification(true);
        } catch (Exception e) {
            metricsService.incrementKafkaNotification(false);
            throw e;
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }
}
