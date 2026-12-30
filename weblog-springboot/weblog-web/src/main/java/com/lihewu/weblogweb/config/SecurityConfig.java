package com.lihewu.weblogweb.config;

import com.lihewu.weblogmoduleadmin.auth.AdminPrincipal;
import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.persistence.AdminAccounts;
import com.lihewu.weblogmodulecommon.utils.Response;
import jakarta.servlet.DispatcherType;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.intercept.AuthorizationFilter;
import org.springframework.security.web.authentication.logout.CompositeLogoutHandler;
import org.springframework.security.web.authentication.logout.CookieClearingLogoutHandler;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.logout.SecurityContextLogoutHandler;
import org.springframework.security.web.authentication.session.ChangeSessionIdAuthenticationStrategy;
import org.springframework.security.web.authentication.session.CompositeSessionAuthenticationStrategy;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.*;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.List;

import static com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum.*;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication
public class SecurityConfig {
    @Bean
    SecurityContextRepository contextRepository() {
        var repository = new HttpSessionSecurityContextRepository();
        repository.setDisableUrlRewriting(true);
        return repository;
    }

    @Bean
    CsrfTokenRepository tokens() {
        return new HttpSessionCsrfTokenRepository();
    }

    @Bean
    SessionAuthenticationStrategy sessionStrategy(CsrfTokenRepository tokens) {
        return new CompositeSessionAuthenticationStrategy(List.of(
                new ChangeSessionIdAuthenticationStrategy(), new CsrfAuthenticationStrategy(tokens)));
    }

    @Bean
    LogoutHandler adminLogout(SecurityContextRepository contexts, CsrfTokenRepository tokens) {
        var clear = new SecurityContextLogoutHandler();
        clear.setSecurityContextRepository(contexts);
        return new CompositeLogoutHandler(new CsrfLogoutHandler(tokens), clear,
                new CookieClearingLogoutHandler("WEBLOGSESSION"));
    }

    @Bean
    SecurityFilterChain security(HttpSecurity http, ObjectMapper json, Environment environment,
                                 AdminAccounts accounts, LogoutHandler logout,
                                 SecurityContextRepository contexts, CsrfTokenRepository tokens) {
        boolean local = environment.matchesProfiles("(dev | test) & !prod");
        http.formLogin(AbstractHttpConfigurer::disable)
                .httpBasic(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .requestCache(AbstractHttpConfigurer::disable)
                .securityContext(config -> config.securityContextRepository(contexts))
                .csrf(config -> {
                    config.csrfTokenRepository(tokens);
                    if (local) config.ignoringRequestMatchers("/test");
                })
                .authorizeHttpRequests(auth -> {
                    auth.dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                            .requestMatchers(HttpMethod.GET, "/admin/csrf").permitAll()
                            .requestMatchers(HttpMethod.POST, "/admin/login").permitAll()
                            .requestMatchers("/admin/**").hasRole("ADMIN")
                            .requestMatchers(HttpMethod.GET, "/articles", "/articles/**").permitAll();
                    if (local) {
                        auth.requestMatchers("/test").permitAll()
                                .requestMatchers(HttpMethod.GET, "/doc.html", "/webjars/**", "/v3/api-docs/**",
                                        "/swagger-ui/**", "/actuator/health", "/favicon.ico").permitAll();
                    }
                    auth.anyRequest().denyAll();
                })
                .exceptionHandling(errors -> errors
                        .authenticationEntryPoint((request, response, ex) -> fail(response, json, UNAUTHENTICATED))
                        .accessDeniedHandler((request, response, ex) ->
                                fail(response, json, ex instanceof CsrfException ? INVALID_CSRF : ACCESS_DENIED)))
                .addFilterBefore(new AdminSessionFilter(accounts, logout, json), AuthorizationFilter.class);
        return http.build();
    }

    static void fail(HttpServletResponse response, ObjectMapper json, ResponseCodeEnum error) throws IOException {
        response.setStatus(error.getStatus().value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), Response.fail(error.getErrorCode(), error.getErrorMessage()));
    }
}
