package com.lihewu.weblogweb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.lihewu")
public class WeblogWebApplication {

    public static void main(String[] args) {
        if (args.length > 0 && ("admin-init".equals(args[0]) || "admin-reset".equals(args[0]))) {
            System.exit(AdminCommand.run(args));
        }
        SpringApplication.run(WeblogWebApplication.class, args);
    }
}
