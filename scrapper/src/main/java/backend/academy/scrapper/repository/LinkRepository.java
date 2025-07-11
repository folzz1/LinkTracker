package backend.academy.scrapper.repository;

import backend.academy.scrapper.entity.LinkEntity;
import backend.academy.scrapper.entity.UserEntity;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkRepository extends JpaRepository<LinkEntity, Long> {
    List<LinkEntity> findByUser(UserEntity user);

    Page<LinkEntity> findByUser(UserEntity user, Pageable pageable);
}
