package backend.academy.scrapper.repository;

import backend.academy.scrapper.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    UserEntity findByChatId(Long chatId);
}
