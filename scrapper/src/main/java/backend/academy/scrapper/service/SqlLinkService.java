package backend.academy.scrapper.service;

import backend.academy.scrapper.entity.LinkEntity;
import backend.academy.scrapper.entity.UserEntity;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Pageable;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;


@Service
@ConditionalOnProperty(name = "access-type", havingValue = "SQL")
@RequiredArgsConstructor
public class SqlLinkService implements LinkService {

    private final JdbcTemplate jdbcTemplate;
    private final ScrapperMetricsService metricsService;

    @Override
    public void addLink(UserEntity user, String url, String description) {
        long startTime = System.currentTimeMillis();
        try {
            String sql = "INSERT INTO link_entity (url, description, user_id) VALUES (?, ?, ?)";
            jdbcTemplate.update(sql, url, description, user.getId());

            String linkType = getLinkType(url);
            metricsService.incrementActiveLink(linkType);
            metricsService.incrementDbOperation("add");
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public void removeLink(UserEntity user, String url) {
        long startTime = System.currentTimeMillis();
        try {
            String sql = "DELETE FROM link_entity WHERE url = ? AND user_id = ?";
            jdbcTemplate.update(sql, url, user.getId());

            String linkType = getLinkType(url);
            metricsService.decrementActiveLink(linkType);
            metricsService.incrementDbOperation("remove");
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }


    @Override
    public List<LinkEntity> getLinks(UserEntity user, Pageable pageable) {
        long startTime = System.currentTimeMillis();
        try {
            String sql = "SELECT * FROM link_entity WHERE user_id = ? LIMIT ? OFFSET ?";
            List<LinkEntity> links = jdbcTemplate.query(
                sql, new Object[] {user.getId(), pageable.getPageSize(), pageable.getOffset()}, new LinkRowMapper());

            links.forEach(link ->
                metricsService.incrementActiveLink(getLinkType(link.getUrl())));
            metricsService.incrementDbOperation("get");
            return links;
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public void updateLinkDescription(UserEntity user, String url, String description) {
        long startTime = System.currentTimeMillis();
        try {
            String sql = "UPDATE link_entity SET description = ? WHERE url = ? AND user_id = ?";
            jdbcTemplate.update(sql, description, url, user.getId());
            metricsService.incrementDbOperation("update");
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    @Override
    public List<UserEntity> getAllUsers() {
        long startTime = System.currentTimeMillis();
        try {
            String sql = "SELECT * FROM user_entity";
            metricsService.incrementDbOperation("getUsers");
            return jdbcTemplate.query(sql, new UserRowMapper());
        } finally {
            metricsService.recordDbOperationTime(System.currentTimeMillis() - startTime);
        }
    }

    private String getLinkType(String url) {
        return url.contains("github.com") ? "github" : "stackoverflow";
    }

    private static class LinkRowMapper implements RowMapper<LinkEntity> {
        @Override
        public LinkEntity mapRow(ResultSet rs, int rowNum) throws SQLException {
            LinkEntity link = new LinkEntity();
            link.setId(rs.getLong("id"));
            link.setUrl(rs.getString("url"));
            link.setDescription(rs.getString("description"));
            return link;
        }
    }

    private static class UserRowMapper implements RowMapper<UserEntity> {
        @Override
        public UserEntity mapRow(ResultSet rs, int rowNum) throws SQLException {
            UserEntity user = new UserEntity();
            user.setId(rs.getLong("id"));
            user.setChatId(rs.getLong("chat_id"));
            user.setUsername(rs.getString("username"));
            return user;
        }
    }
}
