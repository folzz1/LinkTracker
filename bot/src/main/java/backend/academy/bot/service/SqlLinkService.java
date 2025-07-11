package backend.academy.bot.service;

import backend.academy.bot.entity.LinkEntity;
import backend.academy.bot.entity.UserEntity;
import backend.academy.bot.service.metrics.BotMetricsService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@ConditionalOnProperty(name = "access-type", havingValue = "SQL")
@RequiredArgsConstructor
public class SqlLinkService implements LinkService {

    private final JdbcTemplate jdbcTemplate;
    private final BotMetricsService metricsService;

    private final RowMapper<LinkEntity> linkRowMapper = (rs, rowNum) -> {
        LinkEntity link = new LinkEntity();
        link.setId(rs.getLong("id"));
        link.setUrl(rs.getString("url"));
        link.setDescription(rs.getString("description"));
        link.setTags(rs.getString("tags"));
        link.setFilters(rs.getString("filters"));
        return link;
    };

    @Override
    public void addLink(UserEntity user, String url, String description) {
        metricsService.recordDbOperation(() -> {
            String sql = "INSERT INTO link_entity (url, description, user_id) VALUES (?, ?, ?)";
            jdbcTemplate.update(sql, url, description, user.getId());
            metricsService.incrementActiveLink(getLinkType(url));
            metricsService.incrementDbOperation("add");
        }, "add");
    }

    @Override
    public void removeLink(UserEntity user, String url) {
        metricsService.recordDbOperation(() -> {
            String countSql = "SELECT COUNT(*) FROM link_entity WHERE url = ? AND user_id = ?";
            int count = jdbcTemplate.queryForObject(countSql, Integer.class, url, user.getId());

            if (count > 0) {
                String deleteSql = "DELETE FROM link_entity WHERE url = ? AND user_id = ?";
                jdbcTemplate.update(deleteSql, url, user.getId());
                metricsService.decrementActiveLink(getLinkType(url));
            }
            metricsService.incrementDbOperation("remove");
        }, "remove");
    }

    @Override
    public List<LinkEntity> getLinks(UserEntity user) {
        return metricsService.recordDbOperation(() -> {
            String sql = "SELECT * FROM link_entity WHERE user_id = ?";
            List<LinkEntity> links = jdbcTemplate.query(sql, linkRowMapper, user.getId());
            metricsService.incrementDbOperation("get");
            return links;
        }, "get");
    }

    @Override
    public void updateTags(UserEntity user, String url, String tags) {
        metricsService.recordDbOperation(() -> {
            String sql = "UPDATE link_entity SET tags = ? WHERE url = ? AND user_id = ?";
            int updated = jdbcTemplate.update(sql, tags, url, user.getId());
            if (updated > 0) {
                metricsService.incrementDbOperation("update");
            }
        }, "update");
    }

    private String getLinkType(String url) {
        if (url == null) return "unknown";
        return url.contains("github.com") ? "github" :
            url.contains("stackoverflow.com") ? "stackoverflow" : "other";
    }
}
