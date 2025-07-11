package backend.academy.bot.dto;

import java.util.List;

public record AddLinkRequest(String url, String description, List<Long> tgChatIds) {}
