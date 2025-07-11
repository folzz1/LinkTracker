package backend.academy.scrapper.config;

import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.net.ConnectException;
import java.time.Duration;
import java.util.concurrent.TimeoutException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.ClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

@Configuration
public class HttpClientConfig {

    @Value("${scrapper.http.connect-timeout}")
    private int connectTimeout;

    @Value("${scrapper.http.read-timeout}")
    private int readTimeout;

    @Bean
    public RestTemplate defaultRestTemplate(Retry retry) {
        return new RestTemplate(clientHttpRequestFactory());
    }

    @Bean
    public Retry retry(
            @Value("${scrapper.retry.max-attempts}") int maxAttempts,
            @Value("${scrapper.retry.wait-duration}") int waitDuration) {
        return Retry.of(
                "httpRetry",
                RetryConfig.custom()
                        .maxAttempts(maxAttempts)
                        .waitDuration(Duration.ofMillis(waitDuration))
                        .retryOnException(e -> e instanceof TimeoutException || e instanceof ConnectException)
                        .retryOnResult(response -> {
                            if (response instanceof org.springframework.http.ResponseEntity<?> resp) {
                                int statusCode = resp.getStatusCode().value();
                                return statusCode >= 500 && statusCode < 600;
                            }
                            return false;
                        })
                        .build());
    }

    private ClientHttpRequestFactory clientHttpRequestFactory() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return factory;
    }
}
