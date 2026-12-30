package com.lihewu.weblogmoduleadmin.auth;

import com.lihewu.weblogmodulecommon.persistence.AdminAccounts;
import com.lihewu.weblogmodulecommon.persistence.AdminUser;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.UUID;

@Service
public class AdminAuthentication implements AuthenticationManager {
    private final AdminAccounts accounts;
    private final PasswordEncoder passwords;
    private final String absentUserHash;

    public AdminAuthentication(AdminAccounts accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.absentUserHash = passwords.encode(UUID.randomUUID().toString());
    }

    @Override
    public Authentication authenticate(Authentication request) {
        String raw = (String) request.getCredentials();
        if (raw.getBytes(StandardCharsets.UTF_8).length > 72) throw invalidLogin();
        AdminUser user = accounts.findByUsername(request.getName()).orElse(null);
        // 账号不存在与禁用时保持相同的验证成本和响应。
        boolean matches = passwords.matches(raw, user == null ? absentUserHash : user.getPasswordHash());
        if (!matches || user == null || !Boolean.TRUE.equals(user.getEnabled())) throw invalidLogin();
        return UsernamePasswordAuthenticationToken.authenticated(
                new AdminPrincipal(user.getId(), user.getSessionVersion()), null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
    }

    private BadCredentialsException invalidLogin() {
        return new BadCredentialsException("登录失败");
    }
}
