package com.lihewu.weblogweb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.ConfigurableApplicationContext;

import java.io.IOException;
import java.io.InputStream;

@SpringBootApplication(scanBasePackages = "com.lihewu")
public class WeblogWebApplication {

    public static void main(String[] args) throws IOException {
        if (args.length > 0 && ("admin-init".equals(args[0]) || "admin-reset".equals(args[0]))) {
            System.exit(AdminCommand.run(args));
        }
        var context = SpringApplication.run(WeblogWebApplication.class, args);
        if (args.length > 0 && "local-managed".equals(args[0]) && context.getEnvironment().matchesProfiles("dev")) {
            awaitLauncher(System.in, context);
        }
    }

    // 联合启动器独占子进程的标准输入。父进程关闭管道或退出，触发 Spring 正常停机。
    static void awaitLauncher(InputStream input, ConfigurableApplicationContext context) throws IOException {
        try (context) {
            while (input.read() != -1) {
                // 不接受命令，仅等待 EOF。
            }
        }
    }
}
