package backend.academy.scrapper.service;

import backend.academy.scrapper.entity.LinkEntity;
import backend.academy.scrapper.entity.UserEntity;
import java.util.List;
import org.springframework.data.domain.Pageable;

public interface LinkService {
    void addLink(UserEntity user, String url, String description);

    void removeLink(UserEntity user, String url);

    List<LinkEntity> getLinks(UserEntity user, Pageable pageable);

    void updateLinkDescription(UserEntity user, String url, String description);

    List<UserEntity> getAllUsers();
}
