package backend.academy.scrapper.client;

import backend.academy.scrapper.ScrapperConfig;
import backend.academy.scrapper.dto.*;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

@Component
public class GitHubClient {

    private final RestTemplate restTemplate;
    private final ScrapperConfig scrapperConfig;

    public GitHubClient(RestTemplate restTemplate, ScrapperConfig scrapperConfig) {
        this.restTemplate = restTemplate;
        this.scrapperConfig = scrapperConfig;
    }

    public GitHubRepoResponse getRepositoryInfo(String owner, String repo) {
        String url = String.format("https://api.github.com/repos/%s/%s", owner, repo);
        HttpHeaders headers = createGitHubHeaders();
        try {
            ResponseEntity<GitHubRepoResponse> response = restTemplate.exchange(
                    url, HttpMethod.GET, new org.springframework.http.HttpEntity<>(headers), GitHubRepoResponse.class);
            return response.getBody();
        } catch (HttpClientErrorException e) {
            System.err.println("Ошибка при получении информации о репозитории GitHub: " + e.getMessage());
            return null;
        }
    }

    public List<GitHubPullRequest> getPullRequests(String owner, String repo) {
        String url = String.format(
                "https://api.github.com/repos/%s/%s/pulls?state=all&sort=created&direction=desc", owner, repo);

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + scrapperConfig.githubToken());
        headers.set("Accept", "application/vnd.github+json");

        try {
            ResponseEntity<GitHubPullRequest[]> response =
                    restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(headers), GitHubPullRequest[].class);

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return Arrays.asList(response.getBody());
            }
        } catch (Exception e) {
        }
        return List.of();
    }

    public List<GitHubIssue> getIssues(String owner, String repo) {
        String url = String.format("https://api.github.com/repos/%s/%s/issues?state=all", owner, repo);
        HttpHeaders headers = createGitHubHeaders();
        try {
            ResponseEntity<GitHubIssue[]> response = restTemplate.exchange(
                    url, HttpMethod.GET, new org.springframework.http.HttpEntity<>(headers), GitHubIssue[].class);
            return Arrays.asList(Objects.requireNonNull(response.getBody()));
        } catch (Exception e) {
            return List.of();
        }
    }

    private HttpHeaders createGitHubHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + scrapperConfig.githubToken());
        headers.set("Accept", "application/vnd.github+json");
        return headers;
    }
}
