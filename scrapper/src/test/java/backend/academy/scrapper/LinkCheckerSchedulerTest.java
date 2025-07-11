package backend.academy.scrapper;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import backend.academy.scrapper.client.GitHubClient;
import backend.academy.scrapper.client.StackOverflowClient;
import backend.academy.scrapper.dto.*;
import backend.academy.scrapper.entity.LinkEntity;
import backend.academy.scrapper.entity.UserEntity;
import backend.academy.scrapper.scheduler.LinkCheckerScheduler;
import backend.academy.scrapper.service.LinkService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.client.RestTemplate;

@ExtendWith(MockitoExtension.class)
class LinkCheckerSchedulerTest {

    @Mock
    private GitHubClient gitHubClient;

    @Mock
    private StackOverflowClient stackOverflowClient;

    @Mock
    private LinkService linkService;

    @Mock
    private ScrapperConfig scrapperConfig;

    @Mock
    private RestTemplate restTemplate;

    @InjectMocks
    private LinkCheckerScheduler scheduler;

    @Test
    void noUsers_doNothing() {
        when(linkService.getAllUsers()).thenReturn(List.of());

        scheduler.checkLinks();

        verify(linkService).getAllUsers();
        verifyNoMoreInteractions(linkService);
    }

    @Test
    void githubLink_noUpdates() {
        when(scrapperConfig.pageSize()).thenReturn(10);

        UserEntity user = new UserEntity();
        user.setChatId(1L);

        LinkEntity link = new LinkEntity();
        link.setUrl("https://github.com/owner/repo");
        link.setDescription("2023-01-01T00:00:00Z");

        when(linkService.getAllUsers()).thenReturn(List.of(user));
        when(linkService.getLinks(eq(user), any())).thenReturn(List.of(link)).thenReturn(List.of());

        when(gitHubClient.getRepositoryInfo("owner", "repo"))
                .thenReturn(new GitHubRepoResponse("2023-01-01T00:00:00Z"));

        scheduler.checkLinks();

        verify(gitHubClient).getRepositoryInfo("owner", "repo");
        verify(linkService, never()).updateLinkDescription(any(), any(), any());
    }

    @Test
    void githubLink_newPullRequest() {
        when(scrapperConfig.pageSize()).thenReturn(10);

        UserEntity user = new UserEntity();
        user.setChatId(1L);

        LinkEntity link = new LinkEntity();
        link.setUrl("https://github.com/owner/repo");

        when(linkService.getAllUsers()).thenReturn(List.of(user));
        when(linkService.getLinks(eq(user), any())).thenReturn(List.of(link)).thenReturn(List.of());

        when(gitHubClient.getRepositoryInfo("owner", "repo"))
                .thenReturn(new GitHubRepoResponse("2023-01-01T00:00:00Z"));
        when(gitHubClient.getPullRequests("owner", "repo"))
                .thenReturn(List.of(new GitHubPullRequest(
                        "PR Title", new GitHubUser("user"), "2023-01-01T00:00:00Z", "Body", "url")));

        scheduler.checkLinks();

        verify(gitHubClient).getPullRequests("owner", "repo");
        verify(linkService).updateLinkDescription(user, link.getUrl(), "2023-01-01T00:00:00Z");
    }

    @Test
    void unknownLinkType_shouldLogWarning() {
        when(scrapperConfig.pageSize()).thenReturn(10);

        UserEntity user = new UserEntity();
        user.setChatId(1L);

        LinkEntity link = new LinkEntity();
        link.setUrl("https://unknown.com/link");

        when(linkService.getAllUsers()).thenReturn(List.of(user));
        when(linkService.getLinks(eq(user), any())).thenReturn(List.of(link)).thenReturn(List.of());

        scheduler.checkLinks();

        verifyNoInteractions(gitHubClient, stackOverflowClient);
    }

    @Test
    void stackoverflowLink_newAnswer() {
        when(scrapperConfig.pageSize()).thenReturn(10);

        UserEntity user = new UserEntity();
        user.setChatId(1L);

        LinkEntity link = new LinkEntity();
        link.setUrl("https://stackoverflow.com/questions/123");
        link.setDescription("1000");

        when(linkService.getAllUsers()).thenReturn(List.of(user));
        when(linkService.getLinks(eq(user), any())).thenReturn(List.of(link)).thenReturn(List.of());

        StackOverflowQuestionResponse questionResponse =
                new StackOverflowQuestionResponse(List.of(new StackOverflowQuestionResponse.Item(
                        "Question Title", 12, new StackOverflowQuestionResponse.Owner("user"))));

        when(stackOverflowClient.getQuestionInfo(123)).thenReturn(questionResponse);
        when(stackOverflowClient.getAnswers(123))
                .thenReturn(new StackOverflowAnswerResponse(List.of(new StackOverflowAnswerResponse.Item(
                        1, 2000, "Body", new StackOverflowAnswerResponse.Owner("user")))));

        when(stackOverflowClient.getComments(123)).thenReturn(new StackOverflowCommentsResponse(List.of()));

        scheduler.checkLinks();

        verify(stackOverflowClient).getQuestionInfo(123);
        verify(stackOverflowClient).getAnswers(123);
        verify(linkService).updateLinkDescription(user, link.getUrl(), "2000");
    }
}
