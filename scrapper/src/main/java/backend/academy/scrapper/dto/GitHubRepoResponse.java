package backend.academy.scrapper.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GitHubRepoResponse(@JsonProperty("pushed_at") String pushedAt) {}
