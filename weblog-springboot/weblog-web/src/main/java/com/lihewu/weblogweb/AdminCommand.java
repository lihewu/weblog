package com.lihewu.weblogweb;

import com.lihewu.weblogmoduleadmin.auth.AdminPasswordService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** 仅由本机命令行启动。使用父进程的匿名管道接收口令，绝不监听 HTTP。 */
@Slf4j
final class AdminCommand {
    private AdminCommand() {}

    static int run(String[] args) {
        if (System.console() != null) {
            log.error("请使用项目的管理员脚本，禁止在命令行直接输入密码。");
            return 1;
        }
        try (var input = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));
             var context = new SpringApplicationBuilder(WeblogWebApplication.class)
                     .web(WebApplicationType.NONE).run(args)) {
            var service = context.getBean(AdminPasswordService.class);
            String username = input.readLine();
            String nickname = input.readLine();
            char[] password = input.readLine().toCharArray();
            try {
                if ("admin-init".equals(args[0])) service.initialize(username, nickname, password);
                else service.reset(username, password);
                log.info("管理员操作完成。");
                return 0;
            } catch (IllegalArgumentException | IllegalStateException expected) {
                log.warn("管理员操作未完成，请核对账号、密码规则和初始化状态。");
                return 2;
            } finally {
                Arrays.fill(password, (char) 0);
            }
        } catch (Exception error) {
            log.error("管理员操作失败，异常类型={}", error.getClass().getName());
            return 1;
        }
    }
}
