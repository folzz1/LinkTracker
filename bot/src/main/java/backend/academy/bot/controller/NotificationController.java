package backend.academy.bot.controller;

import backend.academy.bot.TrackerBot;
import backend.academy.bot.dto.LinkUpdateRequest;
import backend.academy.bot.service.NotificationService;
import backend.academy.bot.service.NotificationServiceFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "Notification Controller", description = "Обработка уведомлений для бота")
@RestController
@RequestMapping("/notifications")
public class NotificationController {

    private final TrackerBot trackerBot;
    private final NotificationService notificationService;

    public NotificationController(TrackerBot trackerBot, NotificationServiceFactory notificationServiceFactory) {
        this.trackerBot = trackerBot;
        this.notificationService = notificationServiceFactory.getNotificationService();
    }

    @Operation(
            summary = "Отправить уведомление пользователю",
            description = "Отправляет уведомление пользователю через Telegram бота.")
    @ApiResponse(responseCode = "200", description = "Уведомление успешно отправлено")
    @PostMapping
    public ResponseEntity<Void> handleNotification(@RequestBody LinkUpdateRequest request) {
        if (request == null || request.tgChatIds() == null || request.url() == null || request.details() == null) {
            log.warn("Получен некорректный запрос: {}", request);
            return ResponseEntity.badRequest().build();
        }

        boolean allSentSuccessfully = true;

        for (Long chatId : request.tgChatIds()) {
            try {
                String message = "Обновление по ссылке: " + request.url() + "\n" + request.details();

                trackerBot.sendMessage(chatId, message);
            } catch (Exception e) {
                log.error("Ошибка при обработке уведомления для пользователя {}: ", chatId, e);
                allSentSuccessfully = false;
            }
        }

        return allSentSuccessfully
                ? ResponseEntity.ok().build()
                : ResponseEntity.status(207).build();
    }
}
