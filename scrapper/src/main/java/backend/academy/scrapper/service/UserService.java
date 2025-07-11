package backend.academy.scrapper.service;

import backend.academy.scrapper.entity.UserEntity;
import backend.academy.scrapper.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public UserEntity findByChatId(Long chatId) {
        return userRepository.findByChatId(chatId);
    }
}
