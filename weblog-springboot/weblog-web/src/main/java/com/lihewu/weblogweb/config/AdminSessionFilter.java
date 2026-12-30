package com.lihewu.weblogweb.config;

import com.lihewu.weblogmoduleadmin.auth.AdminPrincipal;
import com.lihewu.weblogmodulecommon.persistence.AdminAccounts;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;

import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.SYSTEM_ERROR;
import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.UNAUTHENTICATED;

/** 密码重置和账号停用必须同时使其他浏览器中的旧会话失效。 */
@RequiredArgsConstructor
@Slf4j
final class AdminSessionFilter extends OncePerRequestFilter {
    private static final RequestMatcher ADMIN = PathPatternRequestMatcher.withDefaults().matcher("/admin/**");
    private final AdminAccounts accounts;
    private final LogoutHandler logout;
    private final ObjectMapper json;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !ADMIN.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof AdminPrincipal user) {
            boolean active;
            try {
                active = accounts.activeSession(user.id(), user.version()).isPresent();
            } catch (RuntimeException ex) {
                log.error("会话验证失败，异常类型={}", ex.getClass().getName());
                SecurityConfig.fail(response, json, SYSTEM_ERROR);
                return;
            }
            if (!active) {
                logout.logout(request, response, auth);
                SecurityConfig.fail(response, json, UNAUTHENTICATED);
                return;
            }
        }
        chain.doFilter(request, response);
    }
}
