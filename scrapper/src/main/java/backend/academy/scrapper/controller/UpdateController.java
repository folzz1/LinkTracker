package backend.academy.scrapper.controller;

import backend.academy.scrapper.dto.LinkUpdateRequest;
import backend.academy.scrapper.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "Update Controller", description = "Обработка обновлений по ссылкам")
@RestController
@RequestMapping("/updates")
@RequiredArgsConstructor
public class UpdateController {
    private final NotificationService notificationService;

    @Operation(
            summary = "Отправить уведомление об обновлении",
            description = "Отправляет уведомление об обновлении по ссылке.")
    @ApiResponse(responseCode = "200", description = "Уведомление успешно отправлено")
    @PostMapping
    public ResponseEntity<Void> handleUpdate(@RequestBody LinkUpdateRequest request) {
        log.info("Отправка уведомления: {}", request.url());
        notificationService.send(request);
        return ResponseEntity.ok().build();
    }
}
