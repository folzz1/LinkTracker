package backend.academy.scrapper.service;

import backend.academy.scrapper.entity.LinkEntity;
import backend.academy.scrapper.entity.UserEntity;
import backend.academy.scrapper.repository.LinkRepository;
import backend.academy.scrapper.repository.UserRepository;
import java.util.List;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(name = "access-type", havingValue = "ORM")
@RequiredArgsConstructor
public class OrmLinkService implements LinkService {

    private final LinkRepository linkRepository;
    private final UserRepository userRepository;
    private final ScrapperMetricsService metricsService;

    @Override
    public void addLink(UserEntity user, String url, String description) {
        long startTime = System.currentTimeMillis();
        try {
            LinkEntity link = new LinkEntity();
            link.setUrl(url);
            link.setDescription(description);
            link.setUser(user);
            linkRepository.save(link);

            String linkType = getLinkType(url);
            metricsService.incrementActiveLink(linkType);
            metricsService.incrementDbOperation("add");
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public void removeLink(UserEntity user, String url) {
        long startTime = System.currentTimeMillis();
        try {
            List<LinkEntity> links = linkRepository.findByUser(user);
            links.stream()
                .filter(link -> link.getUrl().equals(url))
                .findFirst()
                .ifPresent(link -> {
                    linkRepository.delete(link);
                    String linkType = getLinkType(url);
                    metricsService.decrementActiveLink(linkType);
                });
            metricsService.incrementDbOperation("remove");
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public List<LinkEntity> getLinks(UserEntity user, Pageable pageable) {
        long startTime = System.currentTimeMillis();
        try {
            List<LinkEntity> links = linkRepository.findByUser(user, pageable).getContent();
            links.forEach(link ->
                metricsService.incrementActiveLink(getLinkType(link.getUrl())));
            metricsService.incrementDbOperation("get");
            return links;
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public void updateLinkDescription(UserEntity user, String url, String description) {
        long startTime = System.currentTimeMillis();
        try {
            List<LinkEntity> links = linkRepository.findByUser(user);
            links.stream()
                .filter(link -> link.getUrl().equals(url))
                .findFirst()
                .ifPresent(link -> {
                    link.setDescription(description);
                    linkRepository.save(link);
                });
            metricsService.incrementDbOperation("update");
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public List<UserEntity> getAllUsers() {
        long startTime = System.currentTimeMillis();
        try {
            metricsService.incrementDbOperation("getUsers");
            return userRepository.findAll();
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    private String getLinkType(String url) {
        return url.contains("github.com") ? "github" : "stackoverflow";
    }
}
