package backend.academy.scrapper.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

public record AddLinkRequest(
        @Schema(description = "URL ссылки", example = "https://github.com/example/repo") String url,
        @Schema(description = "Описание ссылки", example = "Репозиторий Example") String description,
        @Schema(description = "Список ID чатов пользователей", example = "[123456789]") List<Long> tgChatIds) {}
