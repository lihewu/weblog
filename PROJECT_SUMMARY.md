# Weblog 项目整理汇总

> 更新于 2026-12-28。协作流程见 [AGENTS.md V1.1](AGENTS.md)，阶段记录见[工作日志规范](worklogs/README.md)和[模板](worklogs/_TEMPLATE.md)。

## 1. 项目概览

- **定位**：前后端分离的个人博客 / 个人网站（`pom.xml` 中的描述为“前后端分离博客 Weblog By 黎鹤舞”）。
- **架构**：后端 Spring Boot 多模块 Maven 工程（`weblog-springboot`）+ 前端 Vue 3 + TypeScript + Vite 工程（`weblog-vue3`）。
- **代码来源**：按 git 提交记录看，是跟着一套博客实战教程（提交信息含 “3.6 / 3.7 / 3.8 / 3.13” 等章节号）推进的，目前停留在**基础框架搭建阶段**，尚未进入博客业务开发。
- **协作方式**：默认分支 `master`，阶段验收后按当前分支推送到 Gitee 和 GitHub 并分别核验。实际分支、改动和远端状态以 Git 实查为准。
- **决策管理**：第 8 节列出候选方案。重大选型确认后按需新增 `docs/decisions/NNNN-主题.md`，安装仍需逐次确认方式和完整路径。
- **作者标识**：包名 `com.lihewu`，提交者 `lihewu`。

## 2. 技术栈

### 后端
| 项 | 版本 / 说明 |
|---|---|
| Spring Boot | 2.6.3（父 POM 继承 `spring-boot-starter-parent`） |
| Java | POM 目标版本 1.8（本机已装 JDK 17.0.12） |
| Maven | 3.9.16（随项目放在 `weblog-springboot/.tools/`，未入 git） |
| 接口文档 | Knife4j 4.4.0（`knife4j-openapi3-spring-boot-starter`，基于 OpenAPI 3） |
| JSON | Jackson 2.15.2（覆盖了 Boot 默认管理版本）+ `jackson-datatype-jsr310` |
| AOP | `spring-boot-starter-aop`，用于自定义操作日志切面 |
| 参数校验 | `spring-boot-starter-validation` |
| 工具库 | Lombok 1.18.28、Guava 31.1-jre、commons-lang3 3.12.0 |
| 其他 | `spring-boot-starter-actuator`（weblog-web） |
| 仓库源 | Maven 阿里云公共仓库 |

### 前端
| 项 | 版本 / 说明 |
|---|---|
| Vue | ^3.5.42 |
| TypeScript | ~6.0.0 + `vue-tsc` |
| Vite | ^8.2.2 + `vite-plugin-vue-devtools` |
| Node | 要求 `^22.18.0 \|\| >=24.12.0`（本机 v24.15.0 / npm 11.12.1） |
| 其他 | `npm-run-all2`、`@vitejs/plugin-vue`，别名 `@` → `src` |

> 注意：前端目前是 `create-vue` 默认模板，**尚未引入** vue-router、pinia、axios、Element Plus / UI 库等实际开发所需依赖。

## 3. 目录结构

```
weblog/                                 # git 仓库根
├── AGENTS.md                           # 开发约束与协作规范（AI/协作者必读）
├── PROJECT_SUMMARY.md                  # 本文档
├── worklogs/                           # 开发工作日志（生成式软件工程模式）
│   ├── README.md                       # 日志规范
│   ├── _TEMPLATE.md                    # 日志模板
│   └── YYYY-MM-DD-NN-阶段简称.md     # 阶段日志（旧文件保留原名）
├── weblog-springboot/                  # 后端（多模块 Maven）
│   ├── pom.xml                         # 父 POM：统一版本管理、子模块声明
│   ├── .gitignore                      # 忽略 target/、.idea、.tools 等
│   ├── .idea/                          # IDEA 配置（未入 git）
│   ├── .tools/                         # 本地 Maven 3.9.16 + 本地仓库 + test-logback.xml（未入 git）
│   ├── weblog-logs/                    # 运行日志输出目录（本机）
│   ├── weblog-web/                     # 【入口模块】启动类、配置、控制器、打包
│   │   ├── pom.xml
│   │   └── src/main/java/com/lihewu/weblogweb/
│   │       ├── WeblogWebApplication.java
│   │       ├── config/Knife4jConfig.java
│   │       ├── controller/TestController.java
│   │       └── model/User.java
│   │   └── src/main/resources/
│   │       ├── application.yml          # 默认激活 prod
│   │       ├── application-dev.yml      # 空文件
│   │       ├── application-prod.yml     # 日志配置
│   │       └── logback-weblog.xml
│   │   └── src/test/java/...            # 4 个测试类
│   ├── weblog-module-common/           # 【通用模块】工具、异常、响应、AOP、Jackson
│   │   ├── pom.xml
│   │   └── src/main/java/com/lihewu/weblogmodulecommon/
│   │       ├── aspect/{ApiOperationLog, ApiOperationLogAspect}.java
│   │       ├── config/JacksonConfig.java
│   │       ├── enums/ResponseCodeEnum.java
│   │       ├── exception/{BaseExceptionInterface, GlobalExceptionHandler}.java
│   │       └── utils/{Response, JsonUtil}.java
│   │   └── src/main/resources/application.properties
│   └── weblog-module-admin/            # 【管理后台模块】仅有 pom 和空目录，尚无代码
│       └── pom.xml
└── weblog-vue3/                        # 前端（Vue3 + Vite 脚手架）
    ├── package.json / vite.config.ts / tsconfig*.json / index.html
    ├── src/
    │   ├── main.ts, App.vue            # 默认模板入口
    │   └── assets/  components/        # 默认模板示例组件（HelloWorld、TheWelcome 等）
    ├── dist/                           # 一次模板构建产物（未入 git）
    └── node_modules/                   # 依赖已安装（未入 git）
```

## 4. 后端现状（已完成的能力）

### 4.1 模块关系

父工程坐标为 `com.lihewu:weblog-springboot`。2026-12-28 核对本地 [weblog-web/pom.xml](weblog-springboot/weblog-web/pom.xml)，入口模块已删除独立 `groupId`，继承父工程的 `com.lihewu`。该 POM 改动独立于 V1.1 文档提交，换工作区时请核对实际版本。

```
weblog-web (可启动、打包)
 ├── weblog-module-common
 └── weblog-module-admin
       └── weblog-module-common
```
- 启动类：`com.lihewu.weblogweb.WeblogWebApplication`，使用两个 `@ComponentScan`（`com.lihewu` 与 `com.lihewu.weblogmodulecommon.*`）解决多模块包扫描遗漏问题。

### 4.2 统一响应体 `Response<T>`
字段：`success`（boolean）、`data`、`message`、`errorCode`；提供 `success()` / `success(data)` / `fail(...)` 静态方法。

### 4.3 全局异常处理
- `BaseExceptionInterface`：统一异常码/信息接口。
- `ResponseCodeEnum`：实现该接口，目前有 `SYSTEM_ERROR("10000")`、`PARAM_NOT_VALID("10001", "参数错误")`。
- `GlobalExceptionHandler`（`@RestControllerAdvice`）：目前只捕获 `MethodArgumentNotValidException`，把所有字段校验失败的 message 用 `, ` 拼接，返回 HTTP 400 + 统一 `Response.fail`。

### 4.4 参数校验示例
`POST /test`（`TestController#test`）：接收 `@Validated @RequestBody User`，返回 `ResponseEntity<Response<String>>`，成功时 HTTP 200，响应体为 `Response.success("参数没有任何问题")`。`User` 字段规则：
- `username` 非空；`sex` 非空；`age` 非空且 18~100；`email` 非空且格式合法。

### 4.5 自定义操作日志切面
- 注解 `@ApiOperationLog(description = "...")` 标注在方法上。
- `ApiOperationLogAspect` 环绕通知：生成 `traceId`（UUID）放入 MDC → 打印请求描述/入参/类名/方法名 → 执行 → 打印耗时与出参（JSON）→ `finally` 中清空 MDC。
- 入参/出参 JSON 由 `JsonUtil` 序列化，当前未做通用脱敏。接入登录等敏感接口前须限制记录字段并验证脱敏。

### 4.6 Jackson 日期时间统一格式
`JacksonConfig` 注册 `JavaTimeModule`，同时应用于 Spring 管理的 `ObjectMapper` 和独立的 `JsonUtil`：
- `LocalDateTime`：`yyyy-MM-dd HH:mm:ss`
- `LocalDate`：`yyyy-MM-dd`
- `LocalTime`：`HH:mm:ss`

### 4.7 接口文档（Knife4j）
- `Knife4jConfig`：文档标题“Weblog 接口文档”，两个分组 `weblog-web`（扫描 `com.lihewu.weblogweb.controller`）与 `weblog-admin`（扫描 `com.lihewu.weblogmoduleadmin.controller`，当前该包不存在，分组为空）。
- 访问入口：`/doc.html`；OpenAPI JSON：`/v3/api-docs/weblog-web`、`/v3/api-docs/weblog-admin`；`knife4j.setting.language: zh_cn`。

### 4.8 日志
- `logback-weblog.xml`：按天滚动 + 单文件最大 10MB + 保留 30 天；pattern 带 `[TraceId: %X{traceId}]`。
- `dev` profile 只输出控制台；`prod` profile 写文件（同时引入了 CONSOLE appender 定义）。
- 日志级别：root INFO，`com.lihewu` DEBUG。

### 4.9 测试（`weblog-web/src/test`）
| 测试类 | 覆盖内容 |
|---|---|
| `WeblogWebApplicationTests` | 上下文加载、日志打印示例 |
| `JacksonConfigTests` | Java 8 时间序列化/反序列化格式、null 保留、`JsonUtil` 与 Spring `ObjectMapper` 一致 |
| `Knife4jIntegrationTests` | `/doc.html` 可访问、分组文档含 `/test` 接口、两个分组均注册 |
| `TestControllerValidationTests` | 空对象/非法值的校验错误统一返回、合法请求成功返回 |

> 验证结果按阶段记录在工作日志中。已有 `target/`、`dist/` 或历史报告不能证明当前版本通过。

## 5. 前端现状（仅脚手架）

- 由 `npm create vue` 生成的标准模板：`App.vue` 仍是 Vue 默认欢迎页（`HelloWorld` + `TheWelcome` + 图标组件）。
- `main.ts` 中 `import './assets/main.css'` 被注释掉，且没有挂载路由/状态管理。
- `index.html` 标题仍是 `Vite App`，`README.md` 仍是模板说明。
- 已执行过一次 `npm run build`，产物在 `dist/`。
- 脚本：`npm run dev` / `npm run build`（含 `vue-tsc` 类型检查）/ `npm run preview`。

## 6. 已知问题与待确认项

| 位置 | 现状 | 下一步 |
|---|---|---|
| `application.yml` | 实际默认 `prod`，注释写 `dev`，开发配置为空 | 确认默认环境。接入数据源前隔离开发、测试与生产 |
| `logback-weblog.xml` 和环境配置 | 日志目录硬编码且配置重复 | 改用可配置的相对路径，验证各环境输出 |
| 操作日志切面 | 完整记录请求与返回值 | 敏感场景仅记录必要元数据，补脱敏测试 |
| `weblog-vue3/src/main.ts` | 全局样式导入被注释 | 确定样式体系后按需引入 |
| 父 POM | 使用 `${revision}`，Jackson 版本显式覆盖 | 保留现状，若遇构建或兼容问题，先复现再确认调整方案 |
| common 模块配置 | `application.properties` 声明了模块应用名 | 核实对入口配置的影响后决定是否保留 |
| Knife4j 与 Spring Boot | 接口文档已有集成测试 | 版本调整时回归验证文档入口和分组 |

2026-12-28 交接时，4 个 Windows 缓存文件和 `tempCodeRunnerFile.ts` 的删除已在原工作区暂存。该清理未随 V1.1 文档提交，不重复删除或擅自提交。具体范围见[交接记录](worklogs/2026-12-28-02-协作规范V1.1.md)。

## 7. 本地运行方式

- 在 `weblog-springboot/` 内按 [AGENTS.md](AGENTS.md) 第 3.2 节运行 Maven 离线测试、打包或启动。开发时显式指定已核对的非生产环境。启动后检查 `http://localhost:8080/doc.html` 与 `POST /test`。
- 在 `weblog-vue3/` 内使用已有依赖，执行 `npm run dev` 启动开发服务器，`npm run build` 同时执行类型检查和生产构建。
- 本地工具和缓存未入库。缺少运行时、依赖或插件时遵守安装确认规则，不自动安装。

## 8. 后续待办建议（按优先级）

以下均为规划，选型和实施顺序以用户确认为准。

1. **环境与日志**：确认默认 profile，隔离测试资源，修正日志路径和敏感信息输出。
2. **前端起步**：引入 vue-router（前台/后台路由）、pinia、axios（统一请求封装 + 对接 `Response` 结构）、UI 组件库；做布局（前台展示 + 管理后台）和登录页；配置 Vite 代理到后端 8080。
3. **后端基础设施**：接入数据库（MySQL + MyBatis-Plus/MyBatis）、Redis（如需）、统一分页、鉴权（JWT/Sa-Token）、全局异常补充（业务异常 `BizException`、未登录、无权限等）。
4. **后台模块 `weblog-module-admin`**：搭建文章、分类、标签、友链、评论、用户、站点设置等 CRUD 接口（目前只有 pom，无任何代码）。
5. **前台博客接口**：文章列表/详情、归档、分类标签页、评论、站点信息等，放在 `weblog-web` 或新拆模块。
6. **部署**：前端 `dist` 部署 + 后端 jar 部署，日志路径改为相对路径；补充根 README、`.env` 与配置分离。
