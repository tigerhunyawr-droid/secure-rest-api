package com.taimoor.secureapi.config;

import com.taimoor.secureapi.filter.RateLimitFilter;
import com.taimoor.secureapi.filter.RequestIdFilter;
import com.taimoor.secureapi.security.ApiKeyAuthenticationFilter;
import com.taimoor.secureapi.security.RateLimiter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Stateless security: no sessions, no CSRF tokens (there is no browser
 * session to forge against), API-key auth on every {@code /api/**} route,
 * security headers on every response, and public access only for docs and
 * health checks.
 */
@Configuration
@EnableConfigurationProperties(RateLimitProperties.class)
public class SecurityConfig {

    @Bean
    public RateLimiter rateLimiter(RateLimitProperties properties) {
        return new RateLimiter(properties.capacity(), properties.refillPerMinute());
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            @Value("${app.api.key}") String apiKey,
            RateLimiter rateLimiter) throws Exception {

        ApiKeyAuthenticationFilter apiKeyFilter = new ApiKeyAuthenticationFilter(apiKey);
        OncePerRequestFilter rateLimitFilter = new RateLimitFilter(rateLimiter);

        http
                .csrf(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(headers -> headers
                        .contentSecurityPolicy(csp -> csp.policyDirectives(
                                // frame-ancestors 'self' (not 'none') so the dev-only
                                // H2 console can render in its own frames.
                                "default-src 'self'; frame-ancestors 'self'"))
                        // sameOrigin (not DENY) so the dev-only H2 console can render.
                        .frameOptions(frame -> frame.sameOrigin())
                        .referrerPolicy(referrer -> referrer
                                .policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui.html", "/swagger-ui/**",
                                "/v3/api-docs/**",
                                "/actuator/health", "/actuator/info",
                                "/h2-console/**")
                        .permitAll()
                        .requestMatchers("/api/**").hasRole("API")
                        .anyRequest().denyAll())
                .addFilterBefore(new RequestIdFilter(),
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(apiKeyFilter,
                        UsernamePasswordAuthenticationFilter.class)
                .addFilterAfter(rateLimitFilter,
                        ApiKeyAuthenticationFilter.class);

        return http.build();
    }
}
