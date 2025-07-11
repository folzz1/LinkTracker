package backend.academy.bot.config;

import io.github.resilience4j.ratelimiter.RateLimiter;
import io.github.resilience4j.ratelimiter.RateLimiterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class RateLimiterInterceptor implements HandlerInterceptor {

    private final RateLimiter rateLimiter;

    public RateLimiterInterceptor(RateLimiterRegistry rateLimiterRegistry) {
        this.rateLimiter = rateLimiterRegistry.rateLimiter("apiRateLimiter");
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        try {
            boolean permissionGranted = rateLimiter.acquirePermission();

            if (!permissionGranted) {
                response.setStatus(429);
                response.getWriter().write("Rate limit exceeded. Please try again later.");
                return false;
            }
            return true;
        } catch (Exception e) {
            response.setStatus(500);
            response.getWriter().write("An error occurred while processing the request.");
            return false;
        }
    }
}
