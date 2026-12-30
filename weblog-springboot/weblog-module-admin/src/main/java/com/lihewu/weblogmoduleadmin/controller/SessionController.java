package com.lihewu.weblogmoduleadmin.controller;

import com.lihewu.weblogmoduleadmin.auth.AdminPasswordService;
import com.lihewu.weblogmoduleadmin.auth.AdminPrincipal;
import com.lihewu.weblogmoduleadmin.auth.LoginAttempts;
import com.lihewu.weblogmodulecommon.aspect.ApiOperationLog;
import com.lihewu.weblogmodulecommon.enums.ResponseCodeEnum;
import com.lihewu.weblogmodulecommon.exception.BizException;
import com.lihewu.weblogmodulecommon.persistence.AdminAccounts;
import com.lihewu.weblogmodulecommon.utils.Response;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.security.web.authentication.session.SessionAuthenticationStrategy;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin")
@Tag(name = "管理员会话")
@RequiredArgsConstructor
@ConditionalOnWebApplication
public class SessionController {
    private final AuthenticationManager manager;
    private final LoginAttempts attempts;
    private final AdminAccounts accounts;
    private final SecurityContextRepository repository;
    private final SessionAuthenticationStrategy strategy;
    private final LogoutHandler logoutHandler;

    public record LoginForm(
            @NotBlank(message = "请输入用户名")
            @Pattern(regexp = AdminPasswordService.USERNAME, message = "用户名格式错误") String username,
            @NotBlank(message = "请输入密码") @Size(max = 72, message = "密码过长") String password) {
        @Override public String toString() { return "LoginForm[已隐藏]"; }
    }

    public record AdminView(String id, String username, String nickname) {}
    public record CsrfView(String headerName, String token) {}

    @GetMapping("/csrf")
    @Operation(summary = "获取当前会话的请求校验令牌")
    public Response<CsrfView> csrf(@Parameter(hidden = true) CsrfToken token) {
        return Response.success(new CsrfView(token.getHeaderName(), token.getToken()));
    }

    @PostMapping("/login")
    @Operation(summary = "管理员登录")
    @ApiOperationLog(description = "管理员登录")
    public Response<AdminView> login(@Validated @RequestBody LoginForm form,
                                     HttpServletRequest request, HttpServletResponse response) {
        Authentication authenticated = attempts.check(form.username(), request.getRemoteAddr(),
                () -> manager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(
                        form.username(), form.password())));
        AdminView user = current((AdminPrincipal) authenticated.getPrincipal());
        strategy.onAuthentication(authenticated, request, response);
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authenticated);
        SecurityContextHolder.setContext(context);
        repository.saveContext(context, request, response);
        return Response.success(user);
    }

    @GetMapping("/user/info")
    @Operation(summary = "读取当前管理员")
    public Response<AdminView> info(@Parameter(hidden = true) @AuthenticationPrincipal AdminPrincipal principal) {
        return Response.success(current(principal));
    }

    @PostMapping("/logout")
    @Operation(summary = "退出管理后台")
    @ApiOperationLog(description = "管理员退出")
    public Response<Void> logout(HttpServletRequest request, HttpServletResponse response, Authentication authentication) {
        logoutHandler.logout(request, response, authentication);
        return Response.success();
    }

    private AdminView current(AdminPrincipal principal) {
        return accounts.activeSession(principal.id(), principal.version())
                .map(user -> new AdminView(user.getId().toString(), user.getUsername(), user.getNickname()))
                .orElseThrow(() -> new BizException(ResponseCodeEnum.UNAUTHENTICATED));
    }
}
