package backend.academy.scrapper.config;

import backend.academy.scrapper.ScrapperConfig;
import backend.academy.scrapper.service.FailoverNotificationService;
import backend.academy.scrapper.service.HttpNotificationService;
import backend.academy.scrapper.service.KafkaNotificationService;
import backend.academy.scrapper.service.NotificationService;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationConfig {

    @Bean
    public NotificationService notificationService(
        HttpNotificationService http,
        KafkaNotificationService kafka,
        ScrapperConfig config,
        ScrapperMetricsService metricsService) {
        return new FailoverNotificationService(http, kafka, config, metricsService);
    }
}
