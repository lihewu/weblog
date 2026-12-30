package com.lihewu.weblogmodulecommon.config;

import com.fasterxml.jackson.annotation.JsonFormat;
import org.springframework.boot.jackson.autoconfigure.JsonMapperBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import tools.jackson.databind.cfg.DateTimeFeature;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 统一接口和日志中的本地日期时间格式，精确到秒。
 */
@Configuration
public class JacksonConfig {

    @Bean
    public JsonMapperBuilderCustomizer javaTimeCustomizer() {
        return JacksonConfig::configureJavaTime;
    }

    /**
     * 为 Spring 管理的 ObjectMapper 和独立 JSON 工具提供相同的日期转换规则。
     */
    public static JsonMapper.Builder configureJavaTime(JsonMapper.Builder builder) {
        return builder.disable(DateTimeFeature.WRITE_DATES_AS_TIMESTAMPS)
                .withConfigOverride(LocalDateTime.class,
                        config -> config.setFormat(JsonFormat.Value.forPattern("yyyy-MM-dd HH:mm:ss")))
                .withConfigOverride(LocalDate.class,
                        config -> config.setFormat(JsonFormat.Value.forPattern("yyyy-MM-dd")))
                .withConfigOverride(LocalTime.class,
                        config -> config.setFormat(JsonFormat.Value.forPattern("HH:mm:ss")));
    }
}
