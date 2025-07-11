package backend.academy.bot.service;

import backend.academy.bot.entity.UserEntity;
import backend.academy.bot.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserEntity findOrCreateUser(Long chatId, String username) {
        UserEntity user = userRepository.findByChatId(chatId);
        if (user == null) {
            user = new UserEntity();
            user.setChatId(chatId);
            user.setUsername(username);
            userRepository.save(user);
        }
        return user;
    }
}
