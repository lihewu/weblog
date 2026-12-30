package com.lihewu.weblogmodulecommon.utils;

import com.lihewu.weblogmodulecommon.config.JacksonConfig;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** 非 Spring 管理对象使用的 JSON 序列化工具。 */
public final class JsonUtil {
    private static final JsonMapper INSTANCE = JacksonConfig.configureJavaTime(JsonMapper.builder()).build();

    private JsonUtil() {
    }

    public static String toJsonString(Object obj) {
        try {
            return INSTANCE.writeValueAsString(obj);
        } catch (JacksonException e) {
            // 对象文本和异常消息可能包含敏感值。
            return "null";
        }
    }
}
