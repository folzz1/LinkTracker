package backend.academy.bot.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class NotificationServiceFactory {

    @Value("${app.message-transport}")
    private String transportType;

    @Autowired
    @Qualifier("httpNotificationService")
    private NotificationService httpNotificationService;

    @Autowired
    @Qualifier("kafkaNotificationService")
    private NotificationService kafkaNotificationService;

    public NotificationService getNotificationService() {
        return "http".equalsIgnoreCase(transportType) ? httpNotificationService : kafkaNotificationService;
    }
}
