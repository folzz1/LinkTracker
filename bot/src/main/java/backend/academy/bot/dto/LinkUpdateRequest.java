package backend.academy.bot.dto;

import java.util.List;

public record LinkUpdateRequest(List<Long> tgChatIds, String url, String details) {}
