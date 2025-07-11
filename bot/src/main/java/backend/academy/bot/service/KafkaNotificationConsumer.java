package backend.academy.bot.service;

import backend.academy.bot.TrackerBot;
import backend.academy.bot.service.metrics.BotMetricsService;
import backend.academy.scrapper.dto.LinkUpdateRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class KafkaNotificationConsumer {

    private final TrackerBot trackerBot;
    private final BotMetricsService metricsService;

    @KafkaListener(topics = "${kafka.topics.updates}")
    public void consumeUpdate(LinkUpdateRequest request) {
        metricsService.processUserMessage(() -> {
            log.info("Получено обновление ссылки через Kafka: {}", request.url());

            for (Long chatId : request.tgChatIds()) {
                trackerBot.sendMessage(chatId, request.details());
            }

            String linkType = request.url().contains("github") ? "github" : "stackoverflow";
            metricsService.incrementActiveLink(linkType);
        });
    }
}
