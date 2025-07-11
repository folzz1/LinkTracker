package backend.academy.scrapper.client;

import backend.academy.scrapper.dto.StackOverflowAnswerResponse;
import backend.academy.scrapper.dto.StackOverflowCommentsResponse;
import backend.academy.scrapper.dto.StackOverflowQuestionResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class StackOverflowClient {
    private final RestTemplate restTemplate;
    private final String baseUrl = "https://api.stackexchange.com/2.3";

    public StackOverflowClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public StackOverflowQuestionResponse getQuestionInfo(int questionId) {
        String url = String.format("/questions/%d?order=desc&sort=activity&site=stackoverflow", questionId);
        return restTemplate.getForObject(baseUrl + url, StackOverflowQuestionResponse.class);
    }

    public StackOverflowAnswerResponse getAnswers(int questionId) {
        String url = String.format("/questions/%d/answers?order=desc&sort=creation&site=stackoverflow", questionId);
        return restTemplate.getForObject(baseUrl + url, StackOverflowAnswerResponse.class);
    }

    public StackOverflowCommentsResponse getComments(int questionId) {
        String url = String.format("/questions/%d/comments?order=desc&sort=creation&site=stackoverflow", questionId);
        return restTemplate.getForObject(baseUrl + url, StackOverflowCommentsResponse.class);
    }
}
