package com.lihewu.weblogweb.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.context.support.GenericApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;

import java.util.Collections;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.core.env.StandardEnvironment.*;

class ApplicationProfileTests {

    @Test
    void entryModuleOwnsApplicationName() {
        assertThat(config().getProperty("spring.application.name")).isEqualTo("weblog");
    }

    @Test
    void defaultsToDevWithoutForcingAnActiveProfile() {
        ConfigurableEnvironment env = config();
        assertThat(env.getActiveProfiles()).isEmpty();
        assertThat(env.getDefaultProfiles()).containsExactly("dev");
        assertThat(env.getProperty("logging.level.com.lihewu")).isEqualTo("DEBUG");
        assertThat(env.containsProperty("weblog.log-dir")).isFalse();
    }

    @Test
    void testDoesNotLoadDevOrProductionSettings() {
        ConfigurableEnvironment env = config("test");
        assertThat(env.getActiveProfiles()).containsExactly("test");
        assertThat(env.getProperty("spring.main.banner-mode")).isEqualTo("off");
        assertThat(env.containsProperty("logging.level.com.lihewu")).isFalse();
        assertThat(env.containsProperty("weblog.log-dir")).isFalse();
    }

    @Test
    void productionDirectoryIsRelativeAndOverridable() {
        ConfigurableEnvironment env = config("prod");
        assertThat(env.getProperty("weblog.log-dir")).isEqualTo("./weblog-logs");
        env.getPropertySources().addFirst(new MapPropertySource("override",
                Collections.singletonMap("WEBLOG_LOG_DIR", "custom-logs")));
        assertThat(env.getProperty("weblog.log-dir")).isEqualTo("custom-logs");
    }

    // 只解析类路径配置，不刷新容器、不初始化日志或连接外部资源。
    private ConfigurableEnvironment config(String... profiles) {
        try (GenericApplicationContext context = new GenericApplicationContext()) {
            ConfigurableEnvironment env = context.getEnvironment();
            env.getPropertySources().remove(SYSTEM_ENVIRONMENT_PROPERTY_SOURCE_NAME);
            env.getPropertySources().remove(SYSTEM_PROPERTIES_PROPERTY_SOURCE_NAME);
            env.getPropertySources().addFirst(new MapPropertySource("isolated",
                    Collections.singletonMap("spring.config.location", "classpath:/")));
            env.setActiveProfiles(profiles);
            new ConfigDataApplicationContextInitializer().initialize(context);
            return env;
        }
    }
}
