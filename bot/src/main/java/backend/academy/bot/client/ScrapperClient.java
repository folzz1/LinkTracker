package backend.academy.bot.client;

import backend.academy.bot.dto.AddLinkRequest;
import backend.academy.bot.dto.RemoveLinkRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

@Component
public class ScrapperClient {

    private final RestTemplate restTemplate;

    public ScrapperClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    public void addLink(AddLinkRequest request) {
        String url = "http://localhost:8081/links";
        restTemplate.postForObject(url, request, Void.class);
    }

    public void removeLink(RemoveLinkRequest request) {
        String url = "http://localhost:8081/links";
        restTemplate.postForObject(url, request, Void.class);
    }
}
