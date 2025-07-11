package backend.academy.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import backend.academy.bot.repository.LinkRepository; // Импортируйте ваш репозиторий
import backend.academy.bot.repository.UserRepository; // Импортируйте репозиторий для UserEntity
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class TestBDWithORM {

    private static GenericContainer<?> postgresContainer;

    @Autowired
    private LinkRepository linkRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    public void setUp() {
        String postgresUser = System.getenv("POSTGRES_USER");
        String postgresPassword = System.getenv("POSTGRES_PASSWORD");
        String postgresDb = System.getenv("POSTGRES_DB");

        postgresContainer = new GenericContainer<>("postgres:latest")
                .withEnv("POSTGRES_USER", postgresUser)
                .withEnv("POSTGRES_PASSWORD", postgresPassword)
                .withEnv("POSTGRES_DB", postgresDb)
                .withExposedPorts(5432)
                .waitingFor(Wait.forListeningPort());
        postgresContainer.start();
    }

    @AfterEach
    public void tearDown() {
        postgresContainer.stop();
    }

    @Test
    public void testAddLinkWithORM() {
        UserEntity user = new UserEntity();
        userRepository.save(user);

        Long userId = user.getId();
        LinkEntity link = new LinkEntity();
        link.setUrl("http://example.com");
        link.setDescription("Example Description");
        link.setUser(user);

        linkRepository.save(link);

        LinkEntity foundLink = linkRepository.findById(link.getId()).orElse(null);

        assertEquals("http://example.com", foundLink.getUrl());
        assertEquals("Example Description", foundLink.getDescription());
        assertEquals(userId, foundLink.getUser().getId());
    }

    @Test
    public void testUpdateLinkWithORM() {
        UserEntity user = new UserEntity();
        userRepository.save(user);

        LinkEntity link = new LinkEntity();
        link.setUrl("http://example.com");
        link.setDescription("Example Description");
        link.setUser(user);
        linkRepository.save(link);

        link.setDescription("Updated Description");
        linkRepository.save(link);

        LinkEntity foundLink = linkRepository.findById(link.getId()).orElse(null);

        assertEquals("Updated Description", foundLink.getDescription());
    }

    @Test
    public void testRemoveLinkWithORM() {
        UserEntity user = new UserEntity();
        userRepository.save(user);

        Long userId = user.getId();
        LinkEntity link = new LinkEntity();
        link.setUrl("http://example.com");
        link.setDescription("Example Description");
        link.setUser(user);

        linkRepository.save(link);

        linkRepository.delete(link);

        boolean exists = linkRepository.existsById(link.getId());
        assertFalse(exists);
    }
}
