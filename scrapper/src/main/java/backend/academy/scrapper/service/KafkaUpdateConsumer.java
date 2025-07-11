package backend.academy.scrapper.service;

import backend.academy.scrapper.config.RetryableException;
import backend.academy.scrapper.config.ValidationException;
import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class KafkaUpdateConsumer {

    private final ScrapperMetricsService metricsService;

    public KafkaUpdateConsumer(ScrapperMetricsService metricsService) {
        this.metricsService = metricsService;
    }

    @KafkaListener(topics = "${kafka.topics.updates}")
    public void consumeUpdate(LinkUpdateRequest request) {
        String linkType = determineLinkType(request.url());
        metricsService.recordScrapeOperation(() -> {
            try {
                log.info("Получено обновление ссылки: {}", request.url());
                validateUpdateRequest(request);
                processUpdate(request);
                metricsService.incrementActiveLink(linkType);
            } catch (ValidationException e) {
                log.error("Невалидное сообщение: {}", e.getMessage());
                throw e;
            } catch (Exception e) {
                log.error("Ошибка обработки сообщения: {}", e.getMessage());
                throw new RetryableException(e);
            }
        }, linkType);
    }

    private String determineLinkType(String url) {
        if (url == null) return "other";
        return url.contains("github") ? "github" :
            url.contains("stackoverflow") ? "stackoverflow" : "other";
    }

    private void validateUpdateRequest(LinkUpdateRequest request) {
        if (request.url() == null || request.url().isBlank()) {
            throw new ValidationException("URL не может быть пустым");
        }
        if (request.tgChatIds() == null || request.tgChatIds().isEmpty()) {
            throw new ValidationException("Список chatIds не может быть пустым");
        }
    }

    private void processUpdate(LinkUpdateRequest request) {
        log.info("Обработка обновления для URL: {}", request.url());
    }
}
