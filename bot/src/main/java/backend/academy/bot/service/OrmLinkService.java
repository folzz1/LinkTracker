package backend.academy.bot.service;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import backend.academy.bot.repository.LinkRepository;
import backend.academy.bot.service.metrics.BotMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@ConditionalOnProperty(name = "access-type", havingValue = "ORM")
@RequiredArgsConstructor
public class OrmLinkService implements LinkService {

    private final LinkRepository linkRepository;
    private final BotMetricsService metricsService;

    @Override
    @Transactional
    public void addLink(UserEntity user, String url, String description) {
        metricsService.recordDbOperation(() -> {
            LinkEntity link = new LinkEntity();
            link.setUrl(url);
            link.setDescription(description);
            link.setUser(user);
            LinkEntity savedLink = linkRepository.save(link);

            metricsService.incrementActiveLink(getLinkType(url));
            metricsService.incrementDbOperation("add");
        }, "add");
    }

    @Override
    @Transactional
    public void removeLink(UserEntity user, String url) {
        metricsService.recordDbOperation(() -> {
            int deletedCount = linkRepository.deleteByUserAndUrl(user, url);
            if (deletedCount > 0) {
                metricsService.decrementActiveLink(getLinkType(url));
            }
            metricsService.incrementDbOperation("remove");
        }, "remove");
    }

    @Override
    @Transactional(readOnly = true)
    public List<LinkEntity> getLinks(UserEntity user) {
        return metricsService.recordDbOperation(() -> {
            List<LinkEntity> links = linkRepository.findByUser(user);
            metricsService.incrementDbOperation("get");
            return links;
        }, "get");
    }

    @Override
    @Transactional
    public void updateTags(UserEntity user, String url, String tags) {
        metricsService.recordDbOperation(() -> {
            LinkEntity link = linkRepository.findByUserAndUrl(user, url);
            if (link != null) {
                link.setTags(tags);
                linkRepository.save(link);
                metricsService.incrementDbOperation("update");
            }
        }, "update");
    }

    private String getLinkType(String url) {
        if (url == null) return "unknown";
        return url.contains("github.com") ? "github" :
            url.contains("stackoverflow.com") ? "stackoverflow" : "other";
    }
}
