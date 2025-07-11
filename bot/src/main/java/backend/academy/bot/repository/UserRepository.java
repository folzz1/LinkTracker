package backend.academy.bot.repository;

import backend.academy.bot.entity.UserEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<UserEntity, Long> {
    UserEntity findByChatId(Long chatId);
}
