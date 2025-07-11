package backend.academy.bot.service;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import java.util.List;

public interface LinkService {
    void addLink(UserEntity user, String url, String description);

    void removeLink(UserEntity user, String url);

    List<LinkEntity> getLinks(UserEntity user);

    void updateTags(UserEntity user, String url, String tags);
}
