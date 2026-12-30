package com.lihewu.weblogmodulecommon.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

// 扫描放在独立配置中，避免 JSON 等切片测试额外加载数据库。
@Configuration(proxyBeanMethods = false)
@MapperScan("com.lihewu.weblogmodulecommon.persistence.mapper")
public class PersistenceConfig {
}
