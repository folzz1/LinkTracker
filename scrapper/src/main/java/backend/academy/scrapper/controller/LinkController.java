package backend.academy.scrapper.controller;

import backend.academy.scrapper.dto.AddLinkRequest;
import backend.academy.scrapper.dto.LinkResponse;
import backend.academy.scrapper.dto.ListLinksResponse;
import backend.academy.scrapper.entity.UserEntity;
import backend.academy.scrapper.service.LinkService;
import backend.academy.scrapper.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Link Controller", description = "Управление отслеживаемыми ссылками")
@RestController
@RequestMapping("/links")
@RequiredArgsConstructor
public class LinkController {

    private final LinkService linkService;
    private final UserService userService;

    @Operation(
            summary = "Добавить ссылку для отслеживания",
            description = "Добавляет новую ссылку для отслеживания для указанного пользователя.")
    @ApiResponse(responseCode = "200", description = "Ссылка успешно добавлена")
    @ApiResponse(responseCode = "400", description = "Некорректный запрос")
    @PostMapping
    public ResponseEntity<Void> addLink(@RequestBody AddLinkRequest request) {
        if (request.tgChatIds() == null || request.tgChatIds().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        Long chatId = request.tgChatIds().get(0);
        UserEntity user = userService.findByChatId(chatId);
        if (user == null) {
            return ResponseEntity.badRequest().build();
        }
        linkService.addLink(user, request.url(), request.description());
        return ResponseEntity.ok().build();
    }

    @Operation(
            summary = "Удалить ссылку из отслеживания",
            description = "Удаляет ссылку из списка отслеживаемых для указанного пользователя.")
    @ApiResponse(responseCode = "200", description = "Ссылка успешно удалена")
    @ApiResponse(responseCode = "404", description = "Ссылка не найдена")
    @DeleteMapping
    public ResponseEntity<Void> removeLink(
            @RequestParam(required = true) String url, @RequestParam(required = true) Long tgChatId) {
        UserEntity user = userService.findByChatId(tgChatId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        linkService.removeLink(user, url);
        return ResponseEntity.ok().build();
    }

    @GetMapping
    public ResponseEntity<ListLinksResponse> getAllLinks(
            @RequestParam Long tgChatId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        UserEntity user = userService.findByChatId(tgChatId);
        if (user == null) {
            return ResponseEntity.notFound().build();
        }
        Pageable pageable = PageRequest.of(page, size);
        List<LinkResponse> links = linkService.getLinks(user, pageable).stream()
                .map(link -> new LinkResponse(link.getUrl(), link.getDescription()))
                .toList();
        return ResponseEntity.ok(new ListLinksResponse(links, links.size()));
    }
}
