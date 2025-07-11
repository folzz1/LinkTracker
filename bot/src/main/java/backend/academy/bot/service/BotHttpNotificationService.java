package backend.academy.bot.service;

import backend.academy.bot.service.metrics.BotMetricsService;
import backend.academy.scrapper.dto.LinkUpdateRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Slf4j
@Service
public class BotHttpNotificationService implements NotificationService {

    private final RestTemplate restTemplate;
    private final KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate;
    private final String kafkaTopic;
    private final BotMetricsService metricsService;
    private final String botBaseUrl;

    public BotHttpNotificationService(
        RestTemplate restTemplate,
        KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate,
        @Value("${kafka.topics.updates}") String kafkaTopic,
        @Value("${bot.base-url}") String botBaseUrl,
        BotMetricsService metricsService) {
        this.restTemplate = restTemplate;
        this.kafkaTemplate = kafkaTemplate;
        this.kafkaTopic = kafkaTopic;
        this.botBaseUrl = botBaseUrl;
        this.metricsService = metricsService;
    }

    @Override
    @Retry(name = "httpRetry", fallbackMethod = "fallbackSend")
    @CircuitBreaker(name = "httpCircuitBreaker", fallbackMethod = "fallbackSend")
    public void sendNotification(LinkUpdateRequest request) {
        long startTime = System.currentTimeMillis();
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            HttpEntity<LinkUpdateRequest> entity = new HttpEntity<>(request, headers);

            restTemplate.postForObject(botBaseUrl + "/notifications", entity, Void.class);
            log.info("Уведомление отправлено через HTTP: {}", request.url());
            metricsService.incrementHttpNotification(true);
        } catch (Exception e) {
            log.error("Ошибка при отправке HTTP уведомления: {}", e.getMessage());
            metricsService.incrementHttpNotification(false);
            throw e;
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }

    public void fallbackSend(LinkUpdateRequest request, Throwable t) {
        long startTime = System.currentTimeMillis();
        try {
            log.error("Fallback: Отправка через Kafka из-за ошибки HTTP: {}", t.getMessage());
            kafkaTemplate.send(kafkaTopic, request);
            metricsService.incrementKafkaNotification(true);
        } catch (Exception e) {
            metricsService.incrementKafkaNotification(false);
            throw e;
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }
}
