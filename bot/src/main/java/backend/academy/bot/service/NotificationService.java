package backend.academy.bot.service;

import backend.academy.scrapper.dto.LinkUpdateRequest;

public interface NotificationService {
    void sendNotification(LinkUpdateRequest request);
}
