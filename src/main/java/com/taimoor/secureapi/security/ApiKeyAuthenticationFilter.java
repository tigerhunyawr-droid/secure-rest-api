package com.taimoor.secureapi.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.AntPathMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Stateless API-key authentication. Clients send the key in the
 * {@code X-API-Key} header; the key is compared in constant time and, on
 * success, a minimal {@code ROLE_API} authentication is placed in the
 * security context. No sessions, no cookies, no user store — this template
 * authenticates <em>clients</em>, not people. For per-user auth, pair it
 * with the JWT starter from Day 1 of this series.
 */
public class ApiKeyAuthenticationFilter extends OncePerRequestFilter {

    public static final String API_KEY_HEADER = "X-API-Key";

    /**
     * Paths that Spring Security permits without authentication (docs,
     * health checks, dev H2 console). The filter must skip these, or it
     * would 401 them before the authorization rules are ever evaluated.
     * Keep in sync with {@code SecurityConfig}.
     */
    private static final String[] PUBLIC_PATHS = {
            "/swagger-ui.html", "/swagger-ui/**",
            "/v3/api-docs/**",
            "/actuator/health", "/actuator/info",
            "/h2-console/**"
    };

    private final AntPathMatcher pathMatcher = new AntPathMatcher();
    private final byte[] expectedKey;

    public ApiKeyAuthenticationFilter(String apiKey) {
        this.expectedKey = apiKey.getBytes(StandardCharsets.UTF_8);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // getServletPath() is empty when the DispatcherServlet is mapped to
        // "/", so match on the request URI (minus any context path) instead.
        String path = request.getRequestURI()
                .substring(request.getContextPath().length());
        for (String pattern : PUBLIC_PATHS) {
            if (pathMatcher.match(pattern, path)) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String presented = request.getHeader(API_KEY_HEADER);
        if (presented == null
                || !MessageDigest.isEqual(presented.getBytes(StandardCharsets.UTF_8), expectedKey)) {
            reject(response);
            return;
        }
        UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                "api-client", null,
                java.util.List.of(new SimpleGrantedAuthority("ROLE_API")));
        SecurityContextHolder.getContext().setAuthentication(auth);
        // Expose the key to the rate limiter without re-reading the header.
        request.setAttribute("apiKey", presented);
        chain.doFilter(request, response);
    }

    private void reject(HttpServletResponse response) throws IOException {
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.getWriter().write("""
                {"type":"https://github.com/tigerhunyawr-droid/secure-rest-api#error-responses","title":"Unauthorized","status":401,"detail":"A valid X-API-Key header is required."}""");
    }
}
