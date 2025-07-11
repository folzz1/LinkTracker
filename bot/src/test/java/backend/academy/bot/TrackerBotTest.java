package backend.academy.bot;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

import backend.academy.bot.client.ScrapperClient;
import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import backend.academy.bot.repository.LinkRepository;
import backend.academy.bot.service.LinkCacheService;
import backend.academy.bot.service.LinkService;
import backend.academy.bot.service.UserService;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.StringRedisSerializer;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@Testcontainers
public class TrackerBotTest {

    @Container
    public static GenericContainer<?> redis =
            new GenericContainer<>(DockerImageName.parse("redis:7.0")).withExposedPorts(6379);

    private TrackerBot trackerBot;
    private TelegramBot telegramBot;
    private ScrapperClient scrapperClient;
    private UserService userService;
    private LinkRepository linkRepository;
    private LinkService linkService;
    private LinkCacheService linkCacheService;
    private BotConfig botConfig;
    private RedisTemplate<String, List<LinkEntity>> redisTemplate;

    @BeforeEach
    public void setUp() {
        telegramBot = mock(TelegramBot.class);
        scrapperClient = mock(ScrapperClient.class);
        userService = mock(UserService.class);
        linkRepository = mock(LinkRepository.class);
        linkService = mock(LinkService.class);
        botConfig = mock(BotConfig.class);

        RedisConnectionFactory connectionFactory = createRedisConnectionFactory();
        ((LettuceConnectionFactory) connectionFactory).start();
        redisTemplate = createRedisTemplate(connectionFactory);
        linkCacheService = new LinkCacheService(redisTemplate);

        when(botConfig.telegramToken()).thenReturn("dummy-token");
        when(botConfig.batchSize()).thenReturn(100);
        when(botConfig.cacheEnabled()).thenReturn(true);

        trackerBot = Mockito.spy(
                new TrackerBot(botConfig, scrapperClient, userService, linkRepository, linkService, linkCacheService));

        doNothing().when(trackerBot).sendMessageInternal(any(SendMessage.class));
    }

    private RedisConnectionFactory createRedisConnectionFactory() {
        RedisStandaloneConfiguration config =
                new RedisStandaloneConfiguration(redis.getHost(), redis.getFirstMappedPort());
        return new LettuceConnectionFactory(config);
    }

    private RedisTemplate<String, List<LinkEntity>> createRedisTemplate(RedisConnectionFactory connectionFactory) {
        RedisTemplate<String, List<LinkEntity>> template = new RedisTemplate<>();
        template.setConnectionFactory(connectionFactory);
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        template.afterPropertiesSet();
        return template;
    }

    @Test
    public void testHandleStart() {
        long chatId = 12345L;
        UserEntity user = new UserEntity();
        user.setChatId(chatId);
        user.setUsername("test_user");

        when(userService.findOrCreateUser(chatId, "test_user")).thenReturn(user);

        trackerBot.handleStart(chatId, user);

        verify(trackerBot).sendMessage(eq(chatId), contains("Привет, test_user! Я бот для отслеживания ссылок."));
    }

    @Test
    public void testHandleHelp() {
        long chatId = 12345L;

        trackerBot.handleHelp(chatId);

        verify(trackerBot).sendMessage(eq(chatId), contains("/start - Начать работу с ботом"));
    }

    @Test
    public void testHandleTrack() {
        long chatId = 12345L;
        String url = "https://github.com/example/repo";
        UserEntity user = new UserEntity();
        user.setChatId(chatId);
        user.setUsername("test_user");

        when(userService.findOrCreateUser(chatId, "test_user")).thenReturn(user);

        trackerBot.handleIdleState(chatId, "/track", user);
        trackerBot.handleAwaitingLinkState(chatId, url, user);

        verify(trackerBot, times(2)).sendMessage(eq(chatId), anyString());
    }

    @Test
    public void testHandleUntrack() {
        long chatId = 12345L;
        String url = "https://github.com/example/repo";
        UserEntity user = new UserEntity();
        user.setChatId(chatId);
        user.setUsername("test_user");

        when(userService.findOrCreateUser(chatId, "test_user")).thenReturn(user);

        trackerBot.handleIdleState(chatId, "/untrack", user);
        trackerBot.handleAwaitingUntrackLinkState(chatId, url, user);

        verify(trackerBot, times(2)).sendMessage(eq(chatId), anyString());
    }
}
