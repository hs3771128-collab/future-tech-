package com.futuretech.shared.infrastructure.ratelimit;

import com.futuretech.shared.domain.audit.AuditEvent;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.Refill;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Order(1)
@RequiredArgsConstructor
public class RateLimitingFilter implements Filter {

    private final AuditEventPublisher auditEventPublisher;

    @Value("${ratelimit.ip.capacity:20}")
    private int ipCapacity;

    @Value("${ratelimit.ip.refill:10}")
    private int ipRefill;

    @Value("${ratelimit.ip.refill-minutes:1}")
    private int ipRefillMinutes;

    @Value("${ratelimit.auth.capacity:5}")
    private int authCapacity;

    @Value("${ratelimit.auth.refill:5}")
    private int authRefill;

    @Value("${ratelimit.auth.refill-minutes:1}")
    private int authRefillMinutes;

    private final Map<String, Bucket> ipBuckets = new ConcurrentHashMap<>();
    private final Map<String, Bucket> authBuckets = new ConcurrentHashMap<>();

    private static final String[] AUTH_PATHS = {
        "/api/auth/login", "/api/auth/register", "/api/auth/forgot-password",
        "/api/auth/reset-password", "/api/auth/verify-email", "/api/auth/resend-verification",
        "/oauth2/authorization", "/login/oauth2/code/"
    };

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        String ip = getClientIp(request);
        String path = request.getRequestURI();

        Bucket bucket = isAuthPath(path) ? getAuthBucket(ip) : getIpBucket(ip);

        if (bucket.tryConsume(1)) {
            chain.doFilter(request, response);
        } else {
            auditEventPublisher.publish(
                AuditEvent.RATE_LIMIT_EXCEEDED,
                null, null, ip, request.getHeader("User-Agent"),
                path, request.getMethod(), false, "Rate limit exceeded"
            );
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"Too many requests. Please try again later.\"}");
        }
    }

    private Bucket getIpBucket(String ip) {
        return ipBuckets.computeIfAbsent(ip, k -> Bucket.builder()
            .addLimit(Bandwidth.classic(ipCapacity, Refill.greedy(ipRefill, Duration.ofMinutes(ipRefillMinutes))))
            .build());
    }

    private Bucket getAuthBucket(String ip) {
        return authBuckets.computeIfAbsent(ip, k -> Bucket.builder()
            .addLimit(Bandwidth.classic(authCapacity, Refill.greedy(authRefill, Duration.ofMinutes(authRefillMinutes))))
            .build());
    }

    private boolean isAuthPath(String path) {
        for (String authPath : AUTH_PATHS) {
            if (path.startsWith(authPath)) return true;
        }
        return false;
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty() && !"unknown".equalsIgnoreCase(xff)) {
            return xff.split(",")[0].trim();
        }
        String xri = request.getHeader("X-Real-IP");
        if (xri != null && !xri.isEmpty()) {
            return xri;
        }
        return request.getRemoteAddr();
    }
}
