package backend.academy.bot;

import backend.academy.bot.client.ScrapperClient;
import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import backend.academy.bot.repository.LinkRepository;
import backend.academy.bot.service.LinkCacheService;
import backend.academy.bot.service.LinkService;
import backend.academy.bot.service.UserService;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.UpdatesListener;
import com.pengrad.telegrambot.model.BotCommand;
import com.pengrad.telegrambot.model.Update;
import com.pengrad.telegrambot.request.SendMessage;
import com.pengrad.telegrambot.request.SetMyCommands;
import com.pengrad.telegrambot.response.BaseResponse;
import com.pengrad.telegrambot.response.SendResponse;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class TrackerBot {

    private final TelegramBot bot;
    private final Map<Long, UserState> userStates = new HashMap<>();
    private final UserService userService;
    private final LinkRepository linkRepository;
    private final ScrapperClient scrapperClient;
    private final LinkService linkService;
    private final LinkCacheService linkCacheService;
    private final BotConfig botConfig;

    public TrackerBot(
            BotConfig botConfig,
            ScrapperClient scrapperClient,
            UserService userService,
            LinkRepository linkRepository,
            LinkService linkService,
            LinkCacheService linkCacheService) {
        this.bot = new TelegramBot(botConfig.telegramToken());
        this.scrapperClient = scrapperClient;
        this.userService = userService;
        this.linkRepository = linkRepository;
        this.linkService = linkService;
        this.linkCacheService = linkCacheService;
        this.botConfig = botConfig;
    }

    @PostConstruct
    public void start() {
        log.info("Запуск бота...");
        setBotCommands();
        bot.setUpdatesListener(
                updates -> {
                    updates.forEach(this::processUpdate);
                    return UpdatesListener.CONFIRMED_UPDATES_ALL;
                },
                e -> log.error("Ошибка при получении обновлений: ", e));
    }

    @PreDestroy
    public void shutdown() {
        log.info("Остановка бота");
        bot.removeGetUpdatesListener();
    }

    private void setBotCommands() {
        BotCommand[] commands = {
            new BotCommand("/start", "Начать работу с ботом"),
            new BotCommand("/help", "Помощь"),
            new BotCommand("/track", "Начать отслеживание ссылки"),
            new BotCommand("/untrack", "Прекратить отслеживание ссылки"),
            new BotCommand("/list", "Показать список отслеживаемых ссылок")
        };

        SetMyCommands request = new SetMyCommands(commands);
        BaseResponse response = bot.execute(request);

        if (response.isOk()) {
            log.info("Команды бота успешно зарегистрированы.");
        } else {
            log.error("Ошибка при регистрации команд бота: {}", response.description());
        }
    }

    private void processUpdate(Update update) {
        long chatId = 0;
        try {
            if (update.message() != null && update.message().text() != null) {
                final String messageText = update.message().text();
                chatId = update.message().chat().id();
                final String username = update.message().from().username();

                log.info("Получено сообщение: '{}' от пользователя {} (@{})", messageText, chatId, username);

                UserEntity user = userService.findOrCreateUser(chatId, username);

                final UserState state = userStates.getOrDefault(chatId, UserState.IDLE);

                switch (state) {
                    case IDLE -> handleIdleState(chatId, messageText, user);
                    case AWAITING_LINK -> handleAwaitingLinkState(chatId, messageText, user);
                    case AWAITING_TAGS -> handleAwaitingTagsState(chatId, messageText, user);
                    case AWAITING_FILTERS -> handleAwaitingFiltersState(chatId, messageText, user);
                    case AWAITING_UNTRACK_LINK -> handleAwaitingUntrackLinkState(chatId, messageText, user);
                    default -> handleUnknownCommand(chatId);
                }
            }
        } catch (Exception e) {
            log.error("Ошибка при обработке сообщения: ", e);
            sendMessage(chatId, "Произошла ошибка. Пожалуйста, попробуйте ещё раз.");
        }
    }

    void handleIdleState(long chatId, String messageText, UserEntity user) {
        switch (messageText) {
            case "/start" -> handleStart(chatId, user);
            case "/help" -> handleHelp(chatId);
            case "/track" -> {
                userStates.put(chatId, UserState.AWAITING_LINK);
                sendMessage(chatId, "Введите ссылку для отслеживания:");
            }
            case "/untrack" -> {
                userStates.put(chatId, UserState.AWAITING_UNTRACK_LINK);
                sendMessage(chatId, "Введите ссылку для прекращения отслеживания:");
            }
            case "/list" -> handleList(chatId, user);
            default -> handleUnknownCommand(chatId);
        }
    }

    void handleStart(long chatId, UserEntity user) {
        log.info("Команда /start от пользователя {} (@{})", chatId, user.getUsername());
        sendMessage(
                chatId,
                "Привет, " + user.getUsername()
                        + "! Я бот для отслеживания ссылок. Используйте /help для списка команд.");
    }

    void handleHelp(long chatId) {
        log.info("Команда /help от пользователя {}", chatId);
        String helpMessage =
                """
        Доступные команды:
        /start - Начать работу с ботом
        /help - Показать это сообщение
        /track - Начать отслеживание ссылки
        /untrack - Прекратить отслеживание ссылки
        /list - Показать список отслеживаемых ссылок
        """;
        sendMessage(chatId, helpMessage);
    }

    void handleAwaitingLinkState(long chatId, String messageText, UserEntity user) {
        log.info("Получена ссылка для отслеживания от пользователя {}: {}", chatId, messageText);
        if (isValidUrl(messageText)) {
            List<LinkEntity> existingLinks = linkRepository.findByUser(user);
            boolean linkExists =
                    existingLinks.stream().anyMatch(link -> link.getUrl().equals(messageText));

            if (linkExists) {
                sendMessage(chatId, "Эта ссылка уже отслеживается.");
                userStates.put(chatId, UserState.IDLE);
            } else {
                LinkEntity link = new LinkEntity();
                link.setUrl(messageText);
                link.setUser(user);
                linkRepository.save(link);
                log.info("Ссылка сохранена в базе данных для пользователя {}: {}", chatId, messageText);
                userStates.put(chatId, UserState.AWAITING_TAGS);
                sendMessage(chatId, "Введите тэги (опционально):");
            }
        } else {
            sendMessage(chatId, "Пожалуйста, введите корректную ссылку.");
        }
    }

    void handleAwaitingTagsState(long chatId, String messageText, UserEntity user) {
        log.info("Получены тэги для ссылки от пользователя {}: {}", chatId, messageText);
        List<LinkEntity> links = linkRepository.findByUser(user);
        LinkEntity link = links.stream()
                .filter(l -> l.getTags() == null || l.getTags().isEmpty())
                .findFirst()
                .orElse(null);

        if (link != null) {
            link.setTags(messageText);
            linkRepository.save(link);
            sendMessage(chatId, "Тэги сохранены.");

            if (botConfig.cacheEnabled()) {
                List<LinkEntity> updatedLinks = linkRepository.findByUser(user);
                linkCacheService.cacheUserLinks(user, updatedLinks);
                log.debug("Кеш для пользователя {} обновлен: {} ссылок", user.getId(), updatedLinks.size());
            }
        } else {
            sendMessage(chatId, "Ошибка: не найдена ссылка для добавления тэгов.");
        }
        userStates.put(chatId, UserState.IDLE);
    }

    private void handleAwaitingFiltersState(long chatId, String messageText, UserEntity user) {
        log.info("Получены фильтры от пользователя {}: {}", chatId, messageText);
        List<LinkEntity> links = linkRepository.findByUser(user);
        if (!links.isEmpty()) {
            LinkEntity link = links.get(links.size() - 1);
            link.setFilters(messageText);
            linkRepository.save(link);

            if (botConfig.cacheEnabled()) {
                List<LinkEntity> updatedLinks = linkRepository.findByUser(user);
                linkCacheService.cacheUserLinks(user, updatedLinks);
                log.debug("Кеш для пользователя {} обновлен: {} ссылок", user.getId(), updatedLinks.size());
            }

            sendMessage(chatId, "Фильтры сохранены.");
        }
        userStates.put(chatId, UserState.IDLE);
    }

    void handleAwaitingUntrackLinkState(long chatId, String messageText, UserEntity user) {
        handleUntrackLink(chatId, messageText, user);
    }

    void handleTrackLink(long chatId, LinkEntity link) {
        log.info("Добавление ссылки для пользователя {}: {}", chatId, link.getUrl());
        linkService.addLink(link.getUser(), link.getUrl(), link.getDescription());
        sendMessage(chatId, "Ссылка добавлена для отслеживания: " + link.getUrl());
    }

    private void handleUntrackLink(long chatId, String linkUrl, UserEntity user) {
        log.info("Прекращение отслеживания ссылки для пользователя {}: {}", chatId, linkUrl);

        if (botConfig.cacheEnabled()) {
            linkCacheService.clearUserCache(user.getId());
            log.debug("Кеш для пользователя {} очищен.", user.getId());
        }

        List<LinkEntity> links = linkRepository.findByUser(user);
        LinkEntity linkToRemove = links.stream()
                .filter(link -> link.getUrl().equals(linkUrl))
                .findFirst()
                .orElse(null);

        if (linkToRemove != null) {
            linkRepository.delete(linkToRemove);

            List<LinkEntity> updatedLinks = linkRepository.findByUser(user);

            if (botConfig.cacheEnabled()) {
                linkCacheService.cacheUserLinks(user, updatedLinks);
                log.debug("Кеш для пользователя {} обновлен: {} ссылок", user.getId(), updatedLinks.size());
            }

            sendMessage(chatId, "Ссылка удалена из отслеживания: " + linkUrl);
        } else {
            sendMessage(chatId, "Ссылка не найдена в списке отслеживаемых: " + linkUrl);
        }
        userStates.put(chatId, UserState.IDLE);
    }

    void handleList(long chatId, UserEntity user) {
        log.info("Запрос списка отслеживаемых ссылок от пользователя {}", chatId);

        try {
            List<LinkEntity> links;

            if (botConfig.cacheEnabled()) {
                links = linkCacheService.getCachedLinks(user);

                if (links == null || links.isEmpty()) {
                    links = linkRepository.findByUser(user);
                    log.debug("Данные взяты из БД для пользователя {}", user.getId());

                    if (!links.isEmpty()) {
                        linkCacheService.cacheUserLinks(user, links);
                    }
                } else {
                    log.debug("Данные взяты из кеша для пользователя {}", user.getId());
                }
            } else {
                links = linkRepository.findByUser(user);
            }

            if (links.isEmpty()) {
                sendMessage(chatId, "Список отслеживаемых ссылок пуст.");
            } else {
                StringBuilder response = new StringBuilder("Отслеживаемые ссылки:\n");
                links.forEach(link -> {
                    response.append("- ").append(link.getUrl());
                    if (link.getTags() != null && !link.getTags().isEmpty()) {
                        response.append(" [").append(link.getTags()).append("]");
                    }
                    response.append("\n");
                });
                sendMessage(chatId, response.toString());
            }
        } catch (Exception e) {
            log.error("Ошибка при получении списка ссылок", e);
            sendMessage(chatId, "Произошла ошибка. Попробуйте позже.");
        }
    }

    void handleUnknownCommand(long chatId) {
        log.warn("Неизвестная команда от пользователя {}", chatId);
        sendMessage(chatId, "Неизвестная команда. Используйте /help для списка доступных команд.");
    }

    public void sendMessage(long chatId, String text) {
        try {
            final SendMessage message = new SendMessage(chatId, text);
            sendMessageInternal(message);
        } catch (Exception e) {
            log.error("Исключение при отправке сообщения: ", e);
        }
    }

    protected void sendMessageInternal(SendMessage message) {
        final SendResponse response = bot.execute(message);
        if (!response.isOk()) {
            log.error("Ошибка отправки сообщения: {}", response.description());
        }
    }

    public TelegramBot getTelegramBot() {
        return bot;
    }

    private enum UserState {
        IDLE,
        AWAITING_LINK,
        AWAITING_TAGS,
        AWAITING_FILTERS,
        AWAITING_UNTRACK_LINK
    }

    private boolean isValidUrl(String url) {
        return url.startsWith("http://") || url.startsWith("https://");
    }
}
