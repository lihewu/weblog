# 阶段 0 · Spring Boot 迁移评估

评估日期为 2026-12-30。本文保留[产品蓝图](product-design.md)阶段 0 的迁移前基线、当时的缓存检查与备选步骤。评估时使用 Spring Boot 2.6.3，Java 编译目标为 1.8。

> 实施更新见[框架迁移日志](../worklogs/2026-12-30-05-SpringBoot框架迁移.md)。已使用 Java 17、Spring Boot 4.2.1 和 Knife4j 5.0.0 完成隔离验证与迁移，未安装中间版本。下文第 3 节的数据库、持久化与认证仍为后续计划。

## 结论

建议保留 JDK 17、Maven 三模块和 Knife4j，先在隔离环境验证 **Spring Boot 4.2.1 + Knife4j 5.0.0**。框架本身的最低要求是 Java 17 和 Maven 3.6.3，本机 JDK 17.0.12 与 Maven 3.9.16 满足版本下限。上线前仍需单独检查 JDK 安全补丁。依据为 [4.2.1 发布公告](https://spring.io/blog/2026/12/17/spring-boot-4-2-1-available-now/)和[该标签下的构建要求](https://raw.githubusercontent.com/spring-projects/spring-boot/v4.2.1/documentation/spring-boot-docs/src/docs/antora/modules/ROOT/pages/system-requirements.adoc)。

[4.2.0 于 2026-11-19 发布](https://spring.io/blog/2026/11/19/spring-boot-4-2-0-available-now/)。按 [Spring Boot 支持政策](https://github.com/spring-projects/spring-boot/wiki/Supported-Versions)，4.2 系列在本次评估时仍处于开源支持期。实施前再核对受支持补丁，每月查看补丁公告并在小版本支持到期前安排升级。主版本变化单独评估。

[Knife4j 官方接入表](https://doc.xiaominfo.com/docs/quick-start/knife4j-5)已明确覆盖 Boot 4.2 的 Servlet MVC。其 Boot 4 starter 引入的 springdoc 3.3.0 落在 [springdoc 兼容矩阵](https://springdoc.org/)的 4.2.x 区间。优先保留现有文档入口与分组。改用 Boot 4.1.x 或替换 Knife4j 需另行确认。

## 1. 本机验证的起点

在 `master` 的 `b4e5248` 上，分别核对工作区和独立导出的 Git 后端源码。工作区 [weblog-web/pom.xml](../weblog-springboot/weblog-web/pom.xml) 已去掉旧的独立 `groupId`，Git 版本仍为 `com.quanxiaoha`。两份均通过离线打包和全部 27 项测试。入口坐标差异未影响当前验证。迁移时需避免整份提交含既有改动的 POM。

| 检查 | 观察结果 |
|---|---|
| 构建和字节码 | 本机 Maven 使用 JDK 17.0.12。独立副本入口 class 主版本号为 52，即 Java 8。admin 目前为空，打包提示空 JAR |
| 运行包 | Spring Boot 2.6.3、Spring MVC 5.3.15、Tomcat 9.0.56、Knife4j 4.4.0、springdoc 1.7.0、Hibernate Validator 6.2.0.Final |
| Jackson | 父 POM 显式管理的 core、databind 为 2.15.2。实际打包的 annotations、datatype-jsr310、datatype-jdk8、YAML 和 parameter-names 仍为 2.13.1 |
| 仅本机启动 | `dev`、`127.0.0.1`、随机端口。文档入口、Swagger 配置和两个分组 JSON 均返回 200。前台含 POST /test，管理组无业务路径 |
| HTTP 契约 | 合法请求 200 且成功。年龄 101 和空对象返回 400 / 10001，非法 JSON 返回 400 / 10002。GET 返回 405 / 10003 并保留 `Allow: POST`，纯文本 POST 返回 415 / 10003 |

已核对环境覆盖，未连接数据库或生产资源。可在 `weblog-springboot/` 使用既有缓存复查当前版本。以下示例适用于本机已设置 `JAVA_HOME` 的 PowerShell。先确认打包成功，再单独启动服务，端口看控制台输出。

```powershell
$repository = (Resolve-Path .tools/maven-repository).Path
.\.tools\apache-maven-3.9.16\bin\mvn.cmd -o "-Dmaven.repo.local=$repository" package
if ($LASTEXITCODE -ne 0) { throw '离线打包未通过' }
& "$env:JAVA_HOME/bin/java.exe" -jar weblog-web/target/weblog-web-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev --server.address=127.0.0.1 --server.port=0
```

## 2. 建议版本和代码影响

下表的 Boot 管理版本依据 [v4.2.1 版本属性](https://raw.githubusercontent.com/spring-projects/spring-boot/v4.2.1/gradle.properties)与[依赖和插件清单](https://raw.githubusercontent.com/spring-projects/spring-boot/v4.2.1/platform/spring-boot-dependencies/build.gradle)。由父 POM 和 BOM 统一管理，子模块避免重复锁版本。

| 范围 | 目标 | 需要验证的改动 |
|---|---|---|
| [父 POM](../weblog-springboot/pom.xml) | Boot parent 和 Maven 插件 4.2.1，Framework 7.1.1，Tomcat 11.0.30 | 将 Java 目标改为 17，移除 1.8 的 source/target 属性，使用[父工程的 release 设置](https://raw.githubusercontent.com/spring-projects/spring-boot/v4.2.1/starter/spring-boot-starter-parent/build.gradle)。保留三模块、`${revision}` 与现有环境选择。用 `javap` 确认主版本号 61 |
| MVC、切面、日志 | `spring-boot-starter-webmvc`、`spring-boot-starter-aspectj`、Actuator 和 Lombok 1.18.48 | 按[模块化变更](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)核对 common 的编译依赖和 web 入口。避免继续覆盖旧 Lombok 版本。回归代理生效、日志脱敏、TraceId 恢复、配置隔离 |
| 参数校验 | Jakarta Validation 3.1.1、Hibernate Validator 9.1.6.Final | [User.java](../weblog-springboot/weblog-web/src/main/java/com/lihewu/weblogweb/model/User.java) 的约束注解从 `javax.validation.constraints` 迁入 `jakarta.validation.constraints`。保留中文消息和年龄边界 |
| 接口文档 | `com.github.xiaoymin:knife4j-openapi3-boot4-spring-boot-starter:5.0.0`，springdoc 3.3.0 | 父 POM、web 和 admin 需一起审查旧 starter。入口统一装配 UI，避免引入两套 springdoc。[分组配置](../weblog-springboot/weblog-web/src/main/java/com/lihewu/weblogweb/config/Knife4jConfig.java) 改用 [org.springdoc.core.models.GroupedOpenApi](https://raw.githubusercontent.com/springdoc/springdoc-openapi/v3.3.0/springdoc-openapi-starter-common/src/main/java/org/springdoc/core/models/GroupedOpenApi.java)。核实旧 `knife4j.setting.language` 的实际效果 |
| JSON | Boot 默认 Jackson 3.1.9 | 移除手动的 2.15.2 覆盖。迁移数据绑定与核心 API 至 `tools.jackson`，保留 Jackson 注解的原包名。日期处理和独立映射器见下文 |
| 测试 | JUnit Jupiter 6.1.3、`spring-boot-starter-webmvc-test` | [MVC 测试 starter](https://raw.githubusercontent.com/spring-projects/spring-boot/v4.2.1/starter/spring-boot-starter-webmvc-test/build.gradle)已包含通用及 Jackson 测试依赖。[AutoConfigureMockMvc](https://docs.spring.io/spring-boot/4.2/api/java/org/springframework/boot/webmvc/test/autoconfigure/AutoConfigureMockMvc.html) 改到 `org.springframework.boot.webmvc.test.autoconfigure`。[JsonTest](https://docs.spring.io/spring-boot/4.2/api/java/org/springframework/boot/test/autoconfigure/json/JsonTest.html) 仍在原包。保留 `@ActiveProfiles("test")` 和独立配置解析测试 |

### 两处需要先写回归断言的行为

1. **异常映射。** [GlobalExceptionHandler](../weblog-springboot/weblog-module-common/src/main/java/com/lihewu/weblogmodulecommon/exception/GlobalExceptionHandler.java) 的覆盖方法目前接收 `HttpStatus`，目标签名接收 `HttpStatusCode`。改用 `getStatusCode()`，复查对 400 的比较。框架基类已处理 `ErrorResponseException`，应核对现有 `ResponseStatusException` 独立处理器是否仍需要。保留 `Response<T>`、状态与协议头，避免默认错误正文改变 API。[框架处理器签名](https://docs.spring.io/spring-framework/docs/7.1.x/javadoc-api/org/springframework/web/servlet/mvc/method/annotation/ResponseEntityExceptionHandler.html) · [状态读取 API](https://raw.githubusercontent.com/spring-projects/spring-framework/v7.1.1/spring-web/src/main/java/org/springframework/web/ErrorResponseException.java)
2. **时间格式。** [Jackson 3 已整合 JSR-310](https://github.com/FasterXML/jackson/wiki/Jackson-Release-3.0)。[JacksonConfig](../weblog-springboot/weblog-module-common/src/main/java/com/lihewu/weblogmodulecommon/config/JacksonConfig.java) 采用 [JsonMapperBuilderCustomizer](https://docs.spring.io/spring-boot/4.2/api/java/org/springframework/boot/jackson/autoconfigure/JsonMapperBuilderCustomizer.html)，与 [JsonUtil](../weblog-springboot/weblog-module-common/src/main/java/com/lihewu/weblogmodulecommon/utils/JsonUtil.java) 共享日期配置。核对独立映射器的构建、异常类型与失败分支，避免序列化失败时把原对象文本传入日志。用现有测试比较日期、时间、日期时间、Instant、null 和反序列化结果。

## 3. 后续持久化与认证边界

本次只检查后续技术路线与迁移目标的衔接。建议在框架迁移单独验收后再接入下列组件，避免数据源或默认安全过滤器改变基线。

- **数据库。** 继续规划独立 MySQL 8.4 LTS、回环地址端口 3307、开发与测试分库分账号。Boot 管理的 `com.mysql:mysql-connector-j:26.10.0` 支持 MySQL 8.4 及以上版本，不指向当前 5.7 实例。[Connector/J 发布说明](https://dev.mysql.com/doc/relnotes/connector-j/en/news-26-10-0.html)
- **持久化。** 候选 `com.baomidou:mybatis-plus-spring-boot4-starter:3.5.19`，由父 POM 统一管理。官方提供 Boot 4 starter。具体组合仍需在隔离库验证建表、映射、事务和回滚。[安装说明](https://baomidou.com/getting-started/install/) · [3.5.19 更新记录](https://baomidou.com/resources/changlog/)
- **认证。** Boot 管理的 Spring Security 7.2.1，计划配套安全测试 starter。沿用服务端 Session、HttpOnly Cookie、BCrypt、CSRF 与[前端认证约定](../weblog-vue3/README.md)。自定义 JSON 登录需验证安全上下文真正写入会话，登录和注销后重新获取 CSRF 令牌。区别过滤器内错误和 MVC 异常，均检查 401、403、429 及 JSON 响应。前台公开页面仍应允许匿名阅读。[会话持久化](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html) · [CSRF 生命周期](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)

## 4. 实施顺序、验收与回退

1. **确认范围和缓存。** 本机项目缓存 `weblog-springboot/.tools/maven-repository/` 缺少目标 Boot parent、BOM、MVC starter、Boot Maven 插件、Knife4j 5、springdoc 3.3.0、Jackson 3.1.9，以及 Compiler 3.16.0、Surefire 3.6.1、Jar 3.5.1 插件。Clean 3.5.0 和 Resources 3.5.0 有主 JAR，未核实全部传递依赖。后续 Security、MyBatis-Plus 和 JDBC 上述目标包也未命中。此检查仅看本地文件。每次安装前另列版本、直接和传递依赖范围、命令、安装级别及本机完整路径，按[协作规范](../AGENTS.md)等用户手动确认。中间版本同样适用。
2. **保留可运行节点。** 固定经验证的源码基线和旧 JAR。按 [Boot 3 迁移指南](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-3.0-Migration-Guide)先过 2.7.x 的末个维护版本，再迁至 3.x 并在 3.5.x 上验证 Jakarta、文档与异常契约。按 [Boot 4 迁移指南](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.0-Migration-Guide)拆分模块和 JSON 迁移，核对 [4.1](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.1-Release-Notes) 与 [4.2](https://github.com/spring-projects/spring-boot/wiki/Spring-Boot-4.2-Release-Notes) 变更后验证目标补丁。中间版本仅供隔离迁移检查。
3. **逐步验收。** 每一步运行完整 Maven 测试、打包和本地启动。移除旧资源后先执行离线 `clean test`。逐一对照现有 7 个测试类、27 个用例及新增断言，不能仅比较总数。重复第 1 节 HTTP 请求，检查 404、405、415、500、校验消息及时间格式。另用浏览器实际打开 `/doc.html`，确认资源加载、中文界面和两个分组可切换。最终同步项目总览、Java 目标版本、测试命令和阶段日志。
4. **回退。** 任一步失败就停止引入下一批变更，保留失败证据。未提交实验保留在隔离目录，使用原源码、原缓存和已验证 JAR 复测。已交付的独立迁移提交通过新增反向提交恢复，先核对范围与用户已有修改，不强推或重写历史。框架迁移不更改数据库，后续建表、备份和回滚另外制定并验证。

当前仍待实测的是目标依赖解析与编译、三模块联动、Knife4j 资源与分组、Jackson 边界、过滤器契约及真实数据库联调。上述 27 项通过只代表旧版基线。
