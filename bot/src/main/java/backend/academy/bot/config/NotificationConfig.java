package backend.academy.bot.config;

import backend.academy.bot.BotConfig;
import backend.academy.bot.service.BotHttpNotificationService;
import backend.academy.bot.service.BotKafkaNotificationService;
import backend.academy.bot.service.NotificationService;
import backend.academy.bot.service.metrics.BotMetricsService;
import backend.academy.scrapper.dto.LinkUpdateRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.client.RestTemplate;

@Configuration
@RequiredArgsConstructor
public class NotificationConfig {

    private final BotConfig botConfig;

    @Bean("httpNotificationService")
    public NotificationService httpNotificationService(
        RestTemplate restTemplate,
        KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate,
        @Value("${kafka.topics.updates}") String kafkaTopic,
        @Value("${bot.base-url}") String botBaseUrl,
        BotMetricsService metricsService) {

        return new BotHttpNotificationService(
            restTemplate,
            kafkaTemplate,
            kafkaTopic,
            botBaseUrl,
            metricsService
        );
    }

    @Bean("kafkaNotificationService")
    public NotificationService kafkaNotificationService(
        KafkaTemplate<String, LinkUpdateRequest> kafkaTemplate,
        @Qualifier("httpNotificationService") NotificationService httpNotificationService,
        @Value("${kafka.topics.updates}") String kafkaTopic,
        BotMetricsService metricsService) {

        return new BotKafkaNotificationService(
            kafkaTemplate,
            httpNotificationService,
            kafkaTopic,
            metricsService
        );
    }

    @Bean
    public NotificationService notificationService(
        @Qualifier("httpNotificationService") NotificationService httpService,
        @Qualifier("kafkaNotificationService") NotificationService kafkaService,
        BotConfig botConfig) {

        return "kafka".equals(botConfig.fallbackTransport())
            ? kafkaService
            : httpService;
    }
}
