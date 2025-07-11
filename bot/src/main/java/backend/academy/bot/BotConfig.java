package backend.academy.bot;

import jakarta.validation.constraints.NotEmpty;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app", ignoreUnknownFields = false)
public record BotConfig(
        @NotEmpty String telegramToken,
        int batchSize,
        boolean cacheEnabled,
        String messageTransport,
        CircuitBreakerConfig circuitBreaker,
        HttpConfig http,
        RateLimitingConfig rateLimiting,
        RetryConfig retry,
        String fallbackTransport) {

    public record CircuitBreakerConfig(
            int failurerateThreshold,
            int minimumRequiredCalls,
            int permittedCallsInHalfOpenState,
            int slidingWindowSize,
            String waitDurationInOpenState) {}

    public record HttpConfig(int connectTimeout, int readTimeout) {}

    public record RateLimitingConfig(int limitForPeriod, String limitRefreshPeriod) {}

    public record RetryConfig(int maxAttempts, int waitDuration) {}
}
