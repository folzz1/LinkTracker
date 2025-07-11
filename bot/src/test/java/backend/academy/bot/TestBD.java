package backend.academy.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
public class TestBD {

    private JdbcTemplate jdbcTemplate;
    private static GenericContainer<?> postgresContainer;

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

        jdbcTemplate = new JdbcTemplate(new DriverManagerDataSource(
                "jdbc:postgresql://" + postgresContainer.getHost() + ":" + postgresContainer.getMappedPort(5432) + "/"
                        + postgresDb,
                postgresUser,
                postgresPassword));

        jdbcTemplate.execute(
                "CREATE TABLE link_entity (id SERIAL PRIMARY KEY, url VARCHAR(255), description VARCHAR(255), user_id BIGINT)");
    }

    @AfterEach
    public void tearDown() {
        jdbcTemplate.execute("DROP TABLE link_entity");
        postgresContainer.stop();
    }

    @Test
    public void testAddLink() {
        UserEntity user = new UserEntity();
        user.setId(1L);

        String sqlInsert = "INSERT INTO link_entity (url, description, user_id) VALUES (?, ?, ?)";
        jdbcTemplate.update(sqlInsert, "http://example.com", "Example Description", user.getId());

        LinkEntity link = jdbcTemplate.queryForObject(
                "SELECT * FROM link_entity WHERE url = ?", new Object[] {"http://example.com"}, (rs, rowNum) -> {
                    LinkEntity l = new LinkEntity();
                    l.setId(rs.getLong("id"));
                    l.setUrl(rs.getString("url"));
                    l.setDescription(rs.getString("description"));
                    return l;
                });

        assertEquals("http://example.com", link.getUrl());
        assertEquals("Example Description", link.getDescription());
    }

    @Test
    public void testUpdateLink() {
        UserEntity user = new UserEntity();
        user.setId(1L);

        String sqlInsert = "INSERT INTO link_entity (url, description, user_id) VALUES (?, ?, ?)";
        jdbcTemplate.update(sqlInsert, "http://example.com", "Example Description", user.getId());

        String sqlUpdate = "UPDATE link_entity SET description = ? WHERE url = ?";
        jdbcTemplate.update(sqlUpdate, "Updated Description", "http://example.com");

        LinkEntity link = jdbcTemplate.queryForObject(
                "SELECT * FROM link_entity WHERE url = ?", new Object[] {"http://example.com"}, (rs, rowNum) -> {
                    LinkEntity l = new LinkEntity();
                    l.setId(rs.getLong("id"));
                    l.setUrl(rs.getString("url"));
                    l.setDescription(rs.getString("description"));
                    return l;
                });

        assertEquals("Updated Description", link.getDescription());
    }

    @Test
    public void testRemoveLink() {
        UserEntity user = new UserEntity();
        user.setId(1L);

        String sqlInsert = "INSERT INTO link_entity (url, description, user_id) VALUES (?, ?, ?)";
        jdbcTemplate.update(sqlInsert, "http://example.com", "Example Description", user.getId());

        String sqlDelete = "DELETE FROM link_entity WHERE url = ? AND user_id = ?";
        jdbcTemplate.update(sqlDelete, "http://example.com", user.getId());

        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM link_entity WHERE url = ?", new Object[] {"http://example.com"}, Integer.class);
        assertEquals(0, count);
    }
}
