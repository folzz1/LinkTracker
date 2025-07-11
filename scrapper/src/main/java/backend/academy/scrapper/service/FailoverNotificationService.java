package backend.academy.scrapper.service;

import backend.academy.scrapper.ScrapperConfig;
import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class FailoverNotificationService implements NotificationService {
    private final HttpNotificationService httpNotificationService;
    private final KafkaNotificationService kafkaNotificationService;
    private final ScrapperConfig config;
    private final ScrapperMetricsService metricsService;

    @Override
    public void send(LinkUpdateRequest request) {
        long startTime = System.currentTimeMillis();
        String transportType = config.messageTransport();
        try {
            if ("http".equalsIgnoreCase(transportType)) {
                httpNotificationService.send(request);
                metricsService.incrementHttpNotification(true);
            } else {
                kafkaNotificationService.send(request);
                metricsService.incrementKafkaNotification(true);
            }
        } catch (Exception ex) {
            log.error("Primary transport failed: {}, switching to fallback", transportType, ex);
            handleFallback(request, transportType);
        } finally {
            metricsService.recordNotificationTime(System.currentTimeMillis() - startTime);
        }
    }

    private void handleFallback(LinkUpdateRequest request, String primaryTransportType) {
        String fallbackType = "http".equals(primaryTransportType) ? "kafka" : "http";
        try {
            if ("http".equals(fallbackType)) {
                httpNotificationService.send(request);
                metricsService.incrementHttpNotification(true);
            } else {
                kafkaNotificationService.send(request);
                metricsService.incrementKafkaNotification(true);
            }
        } catch (Exception fallbackEx) {
            log.error("Both transports failed", fallbackEx);
            if ("http".equals(fallbackType)) {
                metricsService.incrementHttpNotification(false);
            } else {
                metricsService.incrementKafkaNotification(false);
            }
            throw fallbackEx;
        }
    }
}
