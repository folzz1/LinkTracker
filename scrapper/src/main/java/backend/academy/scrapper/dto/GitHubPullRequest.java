package backend.academy.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.Instant;
import java.time.format.DateTimeFormatter;

public record GitHubPullRequest(
        String title,
        GitHubUser user,
        @JsonProperty("created_at") String createdAt,
        String body,
        @JsonProperty("html_url") String htmlUrl) {
    public String getFormattedDate() {
        try {
            Instant instant = Instant.parse(createdAt);
            return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss").format(instant);
        } catch (Exception e) {
            return createdAt;
        }
    }
}
