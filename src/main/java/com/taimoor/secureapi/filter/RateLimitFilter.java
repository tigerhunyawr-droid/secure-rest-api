package com.taimoor.secureapi.filter;

import com.taimoor.secureapi.security.RateLimiter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Enforces the per-API-key rate limit on {@code /api/**}. Runs after the
 * API-key filter, so unauthenticated requests are already rejected with 401
 * and never consume quota. A rejected request gets HTTP 429 plus a
 * {@code Retry-After} header, as clients (and RFC 6585) expect.
 */
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimiter rateLimiter;

    public RateLimitFilter(RateLimiter rateLimiter) {
        this.rateLimiter = rateLimiter;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String apiKey = (String) request.getAttribute("apiKey");
        if (apiKey == null) {
            // No authenticated key (public paths such as /actuator/health):
            // nothing to rate-limit, let the request through.
            chain.doFilter(request, response);
            return;
        }
        if (!rateLimiter.tryConsume(apiKey)) {
            long retryAfter = Math.max(rateLimiter.secondsUntilRefill(apiKey), 1);
            // No SC_TOO_MANY_REQUESTS constant in the Servlet API: use 429.
            response.setStatus(429);
            response.setHeader("Retry-After", String.valueOf(retryAfter));
            response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
            response.getWriter().write("""
                    {"type":"https://github.com/tigerhunyawr-droid/secure-rest-api#error-responses","title":"Too many requests","status":429,"detail":"Rate limit exceeded. Retry after %d seconds.","retryAfterSeconds":%d}"""
                    .formatted(retryAfter, retryAfter));
            return;
        }
        chain.doFilter(request, response);
    }
}
