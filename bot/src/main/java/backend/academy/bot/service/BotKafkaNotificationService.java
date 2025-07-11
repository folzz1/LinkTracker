package backend.academy.bot.service;

import backend.academy.bot.service.metrics.BotMetricsService;
import backend.academy.scrapper.dto.LinkUpdateRequest;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class BotKafkaNotificationService implements NotificationService {

    private final KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate;
    private final NotificationService fallbackService;
    private final String kafkaTopic;
    private final BotMetricsService metricsService;

    public BotKafkaNotificationService(
        KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate,
        @Qualifier("httpNotificationService") NotificationService fallbackService,
        @Value("${kafka.topics.updates}") String kafkaTopic,
        BotMetricsService metricsService) {
        this.kafkaTemplate = kafkaTemplate;
        this.fallbackService = fallbackService;
        this.kafkaTopic = kafkaTopic;
        this.metricsService = metricsService;
    }

    @Override
    @Retry(name = "kafkaRetry", fallbackMethod = "fallbackSend")
    @CircuitBreaker(name = "kafkaCircuitBreaker", fallbackMethod = "fallbackSend")
    public void sendNotification(LinkUpdateRequest request) {
        long startTime = System.currentTimeMillis();
        try {
            kafkaTemplate.send(kafkaTopic, request);
            log.info("Сообщение отправлено в Kafka: {}", request.url());
            metricsService.incrementKafkaNotification(true);
        } catch (Exception e) {
            log.error("Ошибка при отправке в Kafka: {}", e.getMessage());
            metricsService.incrementKafkaNotification(false);
            throw e;
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }

    public void fallbackSend(LinkUpdateRequest request, Throwable t) {
        long startTime = System.currentTimeMillis();
        try {
            log.error("Fallback: Переход на HTTP отправку из-за ошибки Kafka: {}", t.getMessage());
            fallbackService.sendNotification(request);
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }
}
