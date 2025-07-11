package backend.academy.common.dto;

import java.util.List;

public record LinkUpdateRequest(
    List<Long> tgChatIds,
    String url,
    String details
) {}
