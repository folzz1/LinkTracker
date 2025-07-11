package backend.academy.scrapper;

import backend.academy.scrapper.service.LinkService;
import backend.academy.scrapper.service.metrics.ScrapperMetricsService;
import org.mockito.Mockito;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;

@TestConfiguration
public class TestConfig {

    @Bean
    @Primary
    public LinkService linkService() {
        return Mockito.mock(LinkService.class);
    }

    @Bean
    @Primary
    public ScrapperMetricsService scrapperMetricsService() {
        return Mockito.mock(ScrapperMetricsService.class);
    }
}
