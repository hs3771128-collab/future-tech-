package com.futuretech.shared.infrastructure.filter;

import com.futuretech.auth.infrastructure.persistence.UserRepository;
import com.futuretech.shared.domain.audit.AuditEvent;
import com.futuretech.shared.infrastructure.event.AuditEventPublisher;
import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.util.Collection;

@Component
@Order(2)
@RequiredArgsConstructor
public class AuditLoginFilter implements Filter {

    private final AuditEventPublisher auditEventPublisher;
    private final UserRepository userRepository;

    @Override
    public void doFilter(ServletRequest servletRequest, ServletResponse servletResponse,
                         FilterChain chain) throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) servletRequest;
        HttpServletResponse response = (HttpServletResponse) servletResponse;

        if (!isLoginRequest(request)) {
            chain.doFilter(request, response);
            return;
        }

        chain.doFilter(request, response);

        String username = request.getParameter("username");
        int status = response.getStatus();
        boolean success = status == 200 || status == 302;

        String userId = null;
        if (username != null) {
            userId = userRepository.findByUsernameIgnoreCase(username)
                .map(u -> u.getId().toString())
                .orElse(null);
        }

        auditEventPublisher.publish(
            success ? AuditEvent.LOGIN_SUCCESS : AuditEvent.LOGIN_FAILED,
            userId, username, getClientIp(request), request.getHeader("User-Agent"),
            request.getRequestURI(), request.getMethod(), success,
            success ? null : "Authentication failed"
        );
    }

    private boolean isLoginRequest(HttpServletRequest request) {
        if (!"POST".equalsIgnoreCase(request.getMethod())) return false;
        String path = request.getRequestURI();
        return path.equals("/login") || path.equals("/api/auth/login");
    }

    private String getClientIp(HttpServletRequest request) {
        String xff = request.getHeader("X-Forwarded-For");
        if (xff != null && !xff.isEmpty() && !"unknown".equalsIgnoreCase(xff)) {
            return xff.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
