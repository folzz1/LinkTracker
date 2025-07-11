package backend.academy.bot.service;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class LinkCacheService {

    private static final Logger log = LoggerFactory.getLogger(LinkCacheService.class);
    private final RedisTemplate<String, List<LinkEntity>> redisTemplate;

    public LinkCacheService(RedisTemplate<String, List<LinkEntity>> redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    public void cacheUserLinks(UserEntity user, List<LinkEntity> links) {
        String key = "user:" + user.getId() + ":links";
        redisTemplate.opsForValue().set(key, links);
        log.debug("Кеш обновлен для пользователя {}: {} ссылок", user.getId(), links.size());
    }

    public List<LinkEntity> getCachedLinks(UserEntity user) {
        String key = "user:" + user.getId() + ":links";
        List<LinkEntity> links = redisTemplate.opsForValue().get(key);
        log.debug(
                "Получены данные из кеша для пользователя {}: {} ссылок",
                user.getId(),
                links != null ? links.size() : 0);
        return links;
    }

    public void clearUserCache(Long userId) {
        String key = "user:" + userId + ":links";
        redisTemplate.delete(key);
        log.debug("Кеш для пользователя {} очищен.", userId);
    }
}
