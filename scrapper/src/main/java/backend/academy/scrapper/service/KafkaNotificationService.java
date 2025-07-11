package backend.academy.scrapper.service;

import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class KafkaNotificationService implements NotificationService {
    private final KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate;
    private final ScrapperMetricsService metricsService;

    @Value("${kafka.topics.updates}")
    private String topic;

    @Override
    public void send(LinkUpdateRequest request) {
        long startTime = System.currentTimeMillis();
        try {
            kafkaTemplate.send(topic, request).get();
            metricsService.incrementKafkaNotification(true);
        } catch (Exception e) {
            metricsService.incrementKafkaNotification(false);
            throw new RuntimeException("Failed to send Kafka notification", e);
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }
}
