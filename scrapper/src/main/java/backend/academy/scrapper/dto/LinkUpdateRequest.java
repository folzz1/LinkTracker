package backend.academy.scrapper.dto;

import java.util.List;

public record LinkUpdateRequest(List<Long> tgChatIds, String url, String details) {}
