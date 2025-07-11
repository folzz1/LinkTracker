package backend.academy.bot.repository;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkRepository extends JpaRepository<LinkEntity, Long> {
    @EntityGraph(attributePaths = {"user", "user.links"})
    List<LinkEntity> findByUser(UserEntity user);

    int deleteByUserAndUrl(UserEntity user, String url);

    LinkEntity findByUserAndUrl(UserEntity user, String url);
}
