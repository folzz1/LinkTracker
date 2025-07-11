package backend.academy.scrapper.config;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RateLimiterInterceptor implements HandlerInterceptor {

    private final RateLimiterRegistry rateLimiterRegistry;
    private final ConcurrentHashMap<String, RateLimiter> limiterMap = new ConcurrentHashMap<>();

    public RateLimiterInterceptor(RateLimiterRegistry rateLimiterRegistry) {
        this.rateLimiterRegistry = rateLimiterRegistry;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws IOException {
        String clientIp = request.getRemoteAddr();
        RateLimiter rateLimiter =
                limiterMap.computeIfAbsent(clientIp, ip -> rateLimiterRegistry.rateLimiter("ip-rate-limiter-" + ip));

        if (!rateLimiter.acquirePermission()) {
            response.setStatus(429);
            response.getWriter().write("Rate limit exceeded for IP: " + clientIp);
            return false;
        }

        return true;
    }
}
