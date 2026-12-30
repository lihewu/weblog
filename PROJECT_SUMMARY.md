# Weblog 项目整理汇总

> 更新于 2026-12-30。协作流程见 [AGENTS.md V1.3](AGENTS.md)，阶段记录见[工作日志规范](worklogs/README.md)和[模板](worklogs/_TEMPLATE.md)。

## 1. 项目概览

- **定位**：前后端分离的个人博客 / 个人网站（`pom.xml` 中的描述为“前后端分离博客 Weblog By 黎鹤舞”）。
- **架构**：后端 Spring Boot 多模块 Maven 工程（`weblog-springboot`）+ 前端 Vue 3 + TypeScript + Vite 工程（`weblog-vue3`）。
- **当前进度**　后端已接入真实 MySQL 和 MyBatis-Plus，提供基础数据访问和测试接口。前端提供公开首页、数据库文章阅读和管理后台。管理员已可本地初始化、登录、刷新恢复、退出和重置密码。已提供管理员文章列表、Markdown 在线写作和完整发布流程。前后台已共用真实文章数据。Windows 可[一键启动和停止](README.md)。
- **协作方式**：默认分支 `master`，阶段验收后按当前分支推送到 Gitee 和 GitHub 并分别核验。实际分支、改动和远端状态以 Git 实查为准。
- **决策管理**：第 8 节列出已确认的后续方向。重大选型按需记录在 `docs/decisions/NNNN-主题.md`，安装仍需逐次确认方式和完整路径。
- **作者标识**：包名 `com.lihewu`，提交者 `lihewu`。

## 2. 技术栈

### 后端
| 项 | 版本 / 说明 |
|---|---|
| Spring Boot | 4.2.1，继承 `spring-boot-starter-parent` 及其 BOM。Spring MVC 7.1.1、Tomcat 11.0.30 |
| Java | JDK 17，编译目标 17（字节码主版本 61），本机 17.0.12 |
| Maven | 3.9.16（随项目放在 `weblog-springboot/.tools/`，未入 git） |
| 接口文档 | Knife4j 5.0.0（`knife4j-openapi3-boot4-spring-boot-starter`），springdoc 3.3.0 |
| JSON | Jackson 3.1.9（core、databind、YAML），配套 annotations 2.21，均由 BOM 管理 |
| AOP | `spring-boot-starter-aspectj`，用于自定义操作日志切面 |
| 参数校验 | Jakarta Validation 3.1.1、Hibernate Validator 9.1.6.Final |
| 编译辅助 | Lombok 1.18.48，不打入可执行 JAR |
| 管理认证 | Spring Security 7.2.1、服务端 Session、BCrypt 12、CSRF |
| 持久化 | MySQL 8.4.13.1、MyBatis-Plus 3.5.19、Connector/J 26.10.0、HikariCP 7.1.0 |
| 其他 | `spring-boot-starter-actuator`（weblog-web） |
| 仓库源 | Maven Central、阿里云公共仓库 |

### 前端
| 项 | 版本 / 说明 |
|---|---|
| Vue | ^3.5.42 |
| TypeScript | ~6.0.0 + `vue-tsc` |
| Vite | ^8.2.2 + `vite-plugin-vue-devtools` |
| Node | 要求 `^22.18.0 \|\| >=24.12.0`（本机 v24.15.0 / npm 11.12.1） |
| 前端应用 | Vue Router 4.6.4、Pinia 3.0.4、Axios 1.23.0、Element Plus 2.14.10、原生 CSS |
| Markdown | 已锁定 marked 18.4.5 和 DOMPurify 3.5.2，供后台预览与公开阅读共用 |
| 其他 | `npm-run-all2`、`@vitejs/plugin-vue`，别名 `@` → `src` |

前端启动方式和认证契约见[前端说明](weblog-vue3/README.md)。

## 3. 目录结构

```
weblog/                                 # git 仓库根
├── README.md                           # 本地启动入口与排查说明
├── scripts/                            # 数据库、后端本地构建和运行
├── start-weblog.cmd                    # Windows 本地数据库、后端和前端联合启动
├── stop-weblog.cmd                     # 只停止联合启动拥有的服务
├── start-frontend.cmd                  # Windows 双击启动前端
├── AGENTS.md                           # 开发约束与协作规范（AI/协作者必读）
├── PROJECT_SUMMARY.md                  # 本文档
├── docs/                               # 产品设计与架构文档
│   ├── product-design.md               # 个人博客产品与界面设计蓝图（V0.2）
│   └── spring-boot-migration-assessment.md  # 阶段 0 迁移评估与回退步骤
├── worklogs/                           # 开发工作日志（生成式软件工程模式）
│   ├── README.md                       # 日志规范
│   ├── _TEMPLATE.md                    # 日志模板
│   └── YYYY-MM-DD-NN-阶段简称.md     # 阶段日志（旧文件保留原名）
├── weblog-springboot/                  # 后端（多模块 Maven）
│   ├── pom.xml                         # 父 POM：统一版本管理、子模块声明
│   ├── .gitignore                      # 忽略 target/、.idea、.tools 等
│   ├── .idea/                          # IDEA 配置（未入 git）
│   ├── db/{migration,legacy}/          # 版本化增量 SQL 与原公开内容快照
│   ├── .tools/                         # Maven、MySQL、私有配置和备份（未入 git）
│   ├── weblog-web/                     # 【入口模块】启动类、配置、控制器、打包
│   │   ├── pom.xml
│   │   ├── src/main/java/com/lihewu/weblogweb/
│   │       ├── WeblogWebApplication.java
│   │       ├── config/Knife4jConfig.java
│   │       ├── controller/              # 测试与公开文章接口
│   │       ├── article/                 # 已发布内容检索与阅读模型
│   │       └── model/User.java
│   │   ├── src/main/resources/
│   │       ├── application.yml          # 应用名 weblog，默认 dev
│   │       ├── application-dev.yml      # 项目包 DEBUG
│   │       ├── application-prod.yml     # 文件日志目录
│   │       └── logback-weblog.xml
│   │   ├── src/test/resources/application-test.yml
│   │   └── src/test/java/...            # 全量测试和真实数据库集成测试
│   ├── weblog-module-common/           # 【通用模块】工具、异常、响应、AOP、Jackson
│   │   ├── pom.xml
│   │   └── src/main/java/com/lihewu/weblogmodulecommon/
│   │       ├── aspect/{ApiOperationLog, ApiOperationLogAspect}.java
│   │       ├── config/{JacksonConfig, PersistenceConfig}.java
│   │       ├── persistence/              # 账号、文章、Mapper 和数据访问服务
│   │       ├── enums/ResponseCodeEnum.java
│   │       ├── exception/{BaseExceptionInterface, BizException, GlobalExceptionHandler}.java
│   │       └── utils/{Response, JsonUtil}.java
│   └── weblog-module-admin/            # 【管理后台模块】管理员认证与文章管理
│       ├── src/main/java/com/lihewu/weblogmoduleadmin/
│       └── pom.xml
└── weblog-vue3/                        # Vue 3 公开博客和管理后台
    ├── package.json / package-lock.json / vite.config.ts / tsconfig*.json / index.html
    ├── scripts/start-frontend.mjs       # Windows 本地 Vite 启动与重复实例处理
    ├── public/weblog.svg               # 站点标识
    ├── src/
    │   ├── main.ts, App.vue            # 应用入口与路由出口
    │   ├── router/  stores/            # 路由守卫、会话和访客外观偏好
    │   ├── layouts/                    # 公开博客与管理后台独立布局
    │   ├── writing/  components/admin/      # 编辑状态、Markdown、管理组件
    │   ├── journal/  components/journal/ # 公开文章、外观、日历与前台组件
    │   ├── api/                        # 统一请求封装及管理端接口
    │   ├── views/                      # 公开页面、登录、后台首页、404
    │   └── assets/                     # 响应式样式、壁纸与插画
    ├── tests/journal.test.mjs          # Node 内置测试
    ├── dist/                           # 构建产物（未入 git）
    └── node_modules/                   # 依赖（未入 git）
```

## 4. 后端现状（已完成的能力）

### 4.1 模块关系

父工程坐标为 `com.lihewu:weblog-springboot`。[入口模块](weblog-springboot/weblog-web/pom.xml)在 Git 中仍显式声明 `com.quanxiaoha`。原工作区有一行未暂存删除，使其继承父工程的 `com.lihewu`。两种状态均通过迁移后的离线打包和 32 项测试。该坐标清理留待单独处理。

```
weblog-web (可启动、打包)
 ├── weblog-module-common
 └── weblog-module-admin
       └── weblog-module-common
```
- 启动类 `com.lihewu.weblogweb.WeblogWebApplication` 使用 Boot 对 `com.lihewu` 进行组件扫描。`PersistenceConfig` 独立扫描 Mapper，避免干扰 Jackson 切片测试。

### 4.2 统一响应体 `Response<T>`
字段：`success`（boolean）、`data`、`message`、`errorCode`；提供 `success()` / `success(data)` / `fail(...)` 静态方法。

### 4.3 全局异常处理
- `BaseExceptionInterface`：统一异常码/信息接口。
- `ResponseCodeEnum` 维护错误码、公开消息和默认 HTTP 状态。`BizException` 通过枚举指定业务错误。`GlobalExceptionHandler` 复用 Spring MVC 的状态和协议响应头，用 `Response.fail` 返回错误，响应不包含异常堆栈。

| 错误码 | 含义 | HTTP 状态 |
|---|---|---|
| 10000 | 系统错误 | 未知异常为 500，框架指定的其他 5xx 保留 |
| 10001 | 参数错误，约束消息用逗号和空格拼接 | 400 |
| 10002 | 请求体缺失、JSON 格式或类型错误 | 400 |
| 10003 | 其他请求失败 | 保留原状态，如 404、405、415 |
| 10004 | 通用业务失败 | 400 |

### 4.4 参数校验示例
`POST /test`（`TestController#test`）：接收 `@Validated @RequestBody User`，返回 `ResponseEntity<Response<String>>`，成功时 HTTP 200，响应体为 `Response.success("参数没有任何问题")`。`User` 字段规则：
- `username` 非空；`sex` 非空；`age` 非空且 18~100；`email` 非空且格式合法。

### 4.5 自定义操作日志切面
- 注解 `@ApiOperationLog(description = "...")` 标注在方法上。
- `ApiOperationLogAspect` 复用已有 `traceId` 或生成 UUID。仅记录静态描述、方法名、耗时和异常类型。正常及异常返回均恢复原 TraceId，保留其他 MDC 字段。请求、响应与异常文本不进入操作日志。

### 4.6 Jackson 日期时间统一格式
`JacksonConfig` 通过 `JsonMapperBuilderCustomizer` 配置 Jackson 3 内置的时间类型支持。`JsonUtil` 复用同一配置，序列化失败时返回 JSON 文本 `null`，避免泄露原对象内容。保留空值和 `Instant` 的 ISO 格式，本地时间精确到秒。
- `LocalDateTime`：`yyyy-MM-dd HH:mm:ss`
- `LocalDate`：`yyyy-MM-dd`
- `LocalTime`：`HH:mm:ss`

### 4.7 接口文档（Knife4j）
- `Knife4jConfig`：文档标题“Weblog 接口文档”，两个分组 `weblog-web`（扫描 `com.lihewu.weblogweb.controller`）与 `weblog-admin`（扫描 `com.lihewu.weblogmoduleadmin.controller`，包含管理员会话和文章管理接口）。
- 由 `weblog-web` 统一装配。访问 `/doc.html`，在中文界面左上角选择 `weblog-web` 查看测试接口。首次打开可能选择管理组。分组发现地址为 `/v3/api-docs/swagger-config`，对应 `/v3/api-docs/weblog-web`、`/v3/api-docs/weblog-admin`。

### 4.8 日志
- 入口模块统一设置 `spring.application.name=weblog` 和默认环境 `dev`。Spring 测试显式激活 `test`，其配置仅在测试类路径下。两者均只输出控制台。根日志级别 INFO，仅开发环境将 `com.lihewu` 调为 DEBUG。
- 显式启用 `prod` 时，`logback-weblog.xml` 写入进程工作目录下的 `./weblog-logs/weblog.log`。通过 `WEBLOG_LOG_DIR` 覆盖目录。按天和 10 MB 滚动压缩，保留 30 天，启动时清理过期归档。两种输出都包含 TraceId。

### 4.9 测试（`weblog-web/src/test`）
| 测试类 | 覆盖内容 |
|---|---|
| `ArticleApiTests` | 真实会话与分库下的编辑、发布、下架、唯一约束、版本冲突、分页、全文搜索与草稿隔离 |
| `SessionTests`、`LoginAttemptsTests` | 真实账号、会话与 CSRF、限流时间边界、密码轮换、账号停用 |
| `PersistenceTests` | MySQL 8.4 分库隔离、TLS、字符集、约束、账号会话版本、文章乐观锁、发布下架和事务回滚 |
| `WeblogWebApplicationTests` | 实际测试环境与控制台输出、通过 Spring 代理验证年龄上界 |
| `ApplicationProfileTests` | 配置隔离、应用名、默认环境、日志目录覆盖 |
| `ApiOperationLogTests` | 正常和异常路径的敏感信息排除、TraceId 与 MDC 恢复 |
| `ExceptionHandlingTests` | 非法请求体、业务和未知异常、HTTP 状态、Allow 与 Retry-After 响应头、框架错误详情脱敏 |
| `JacksonConfigTests` | 时间读写、精度、非法日期、空值、独立映射器一致性和失败脱敏 |
| `Knife4jIntegrationTests` | `/doc.html` 可访问、两个分组均注册、仅公开组含 `/test` |
| `TestControllerValidationTests` | 空对象/非法值的校验错误统一返回、合法请求成功返回 |

> 验证结果按阶段记录在工作日志中。已有 `target/`、`dist/` 或历史报告不能证明当前版本通过。

### 4.10 持久化

[本地数据库](docs/local-database.md)固定在回环 3307，分开发和测试账号。SQL 版本记录与校验、备份、隔离恢复演练、迁移和数据库启停由 [database.mjs](scripts/database.mjs) 处理。应用不自动建表。账号、文章及其 Mapper 和数据服务位于 common。新版本先在测试库验证。

### 4.11 管理员认证

参阅[使用说明](docs/admin.md)。后台路径只有登录与获取 CSRF 的入口允许匿名调用，其他管理请求都要校验管理员权限。凭据、Session ID 和令牌不写业务日志。重置密码后旧会话失效。文档、健康检查和测试接口限定为本地开发或测试环境，生产关闭 OpenAPI。

### 4.12 文章接口

[文章 API](docs/articles.md) 支持分页、新建草稿、编辑、发布、更新和下架。匿名访客只有已发布内容的查询权限。状态过滤在数据库查询中执行，写入通过版本号避免覆盖。发布时间相同的文章按 ID 排序。修改 slug 会更换公开地址，暂不支持永久删除。

## 5. 前端现状

- `/` 为公开首页，提供个人介绍、导航、最新文章、分类标签、时钟日历、搜索和外观设置。预留的 GitHub 热力图归项目页，首页不展示。查看[前端说明](weblog-vue3/README.md)了解路由和验证方式。
- `/articles` 支持分类和标签交叉筛选，`/articles/:slug` 支持阅读降噪、代码复制和相邻文章导航，桌面显示滚动目录。另有 `/archives` 月度归档和 `/about`。Ctrl/Cmd+K 可检索已发布文章。数据来自[公开读取接口](weblog-vue3/src/api/journal.ts)。[原三篇文章](weblog-springboot/db/legacy/posts.ts)已按来源标识一次性迁入数据库，原有链接保持不变，接口失败时显示可重试提示。
- 春暖、秋实、深夜三套主题支持独立壁纸记忆、刷新随机、手动换图、点缀色和透明度/模糊度调节。仅外观偏好存入本地，后台默认值、上传及布局管理尚未接入。
- `/admin` 指向受保护的 `/admin/dashboard`。登录页为 `/admin/login`。仅后台路由触发会话恢复。各页面懒加载，设置独立标题，未知地址显示 404。
- 使用 Element Plus 按需引入按钮，桌面双栏、移动单栏，提供必填校验、密码显隐、回车提交、防重和错误反馈。
- Pinia 区分待初始化、已登录与未登录。刷新后向后端请求当前用户，恢复失败时不展示受保护内容。仅保留内存状态。浏览器不自行持久化密码、会话标识或登录标记。
- Axios 通过同源 `/api/` 调用服务，Vite 开发代理移除 `/api` 后发往本机 8080。分别处理 HTTP、业务、网络、超时及响应格式异常。写操作前获取 CSRF 令牌。
- `/admin/topics` 管理分类和标签，按名称去重，停用前检查关联。每篇文章可选一个分类、最多十个标签。草稿关联不计入公开分类与标签。
- `/admin/articles` 管理文章，`/admin/articles/new` 与 `/admin/articles/:id/edit` 支持正文输入、预览、摘要、封面、地址、草稿、发布、更新、下架、版本冲突和未保存提醒。参阅[写作说明](weblog-vue3/README.md)。
- 真实管理员登录、刷新会话、身份展示、退出和限流反馈已联调。没有预设账号，使用根目录 `admin-weblog.cmd` 设置。

## 6. 已知问题与待确认项

| 位置 | 现状 | 下一步 |
|---|---|---|
| 登录与持久化 | 真实认证已验证，限流仅在当前进程生效 | 部署前核对反向代理来源与管理入口访问控制 |
| 接口文档 | 开发环境可访问文档和分组 JSON | 部署前单独确认生产环境的文档访问策略 |
| JDK | 保留现有 17.0.12 | 部署前复核受支持的安全补丁，升级按安装规则另行确认 |

2026-12-28 交接时，4 个 Windows 缓存文件和 `tempCodeRunnerFile.ts` 的删除已在原工作区暂存。该清理未随 V1.1 文档提交，不重复删除或擅自提交。具体范围见[交接记录](worklogs/2026-12-28-02-协作规范V1.1.md)。

## 7. 本地运行方式

- 公开文章和后台都需要数据库与后端，详见[本地说明](docs/local-database.md)。推荐 Windows 双击 [start-weblog.cmd](start-weblog.cmd) 联合启动，使用 [stop-weblog.cmd](stop-weblog.cmd) 关闭本流程启动的服务。仅调试前端时可单独双击 [start-frontend.cmd](start-frontend.cmd)。优先使用 `http://127.0.0.1:5182/`，实际端口以服务窗口为准。保留该窗口，按 Ctrl+C 停止。复用与排查见[启动说明](README.md)。
- 在仓库根目录按 [AGENTS.md](AGENTS.md) 第 3.2 节运行 Maven 离线测试、打包或启动。开发时显式指定已核对的非生产环境。启动后检查 `http://127.0.0.1:8080/doc.html` 与 `POST /test`。
- 在 `weblog-vue3/` 内使用已有依赖，执行 `npm run dev` 启动开发服务器，`npm run build` 同时执行类型检查和生产构建。执行 `node --test tests/*.test.mjs` 回归公开文章、写作、外观和日历。
- 本地工具和缓存未入库。缺少运行时、依赖或插件时遵守安装确认规则，不自动安装。

## 8. 已确认的后续方向

保留 Maven 三模块和现有前端工程。阶段 0 已完成[迁移评估](docs/spring-boot-migration-assessment.md)和[后端框架迁移](worklogs/2026-12-30-05-SpringBoot框架迁移.md)。公开前台视觉与交互暂时冻结。

已确认并完成[环境准备](worklogs/2026-12-30-06-本地开发环境准备.md)。项目本地 MySQL 8.4.13.1 Windows ZIP 已验签解压，三项可执行文件报告 8.4.13。MyBatis-Plus 3.5.19、Connector/J 26.10.0、Spring Security 7.2.1 及配套测试依赖已在项目 Maven 仓库中备好。新安装仍按协作规范单独确认。

1. 已完成[持久化层](worklogs/2026-12-30-07-数据库与持久化.md)，分库分账号，建表、映射、事务与回滚已验收。
2. 已交付[管理员认证](worklogs/2026-12-30-08-真实管理员认证.md)，本地开发库由所有者自行初始化。
3. [文章后端](worklogs/2026-12-30-09-文章管理与公开接口.md)已完成。[后台写作](worklogs/2026-12-30-10-后台文章管理与在线写作.md)已验收。[公开数据接入](worklogs/2026-12-30-11-公开文章迁移与真实阅读.md)已完成。[分类标签管理](worklogs/2026-12-30-12-分类标签管理与关联.md)已完成。[本地联合启停](worklogs/2026-12-30-13-Windows联合启动与停止.md)已通过。[综合回归和恢复演练](worklogs/2026-12-30-14-综合验收与部署准备.md)已通过。
4. 参照[部署准备清单](docs/deployment-preparation.md)另行安排隔离上线演练。此轮只做本地验证，尚未部署到公网。

个人博客产品功能与界面设计蓝图已修订至 V0.2（轻二次元实用导向、ShokaX 动效 + Bento 毛玻璃融合、亮/暗双壁纸与阅读页降噪体系），见 [product-design.md](docs/product-design.md)；后续按阶段进入具体设计与开发，生产部署留待后续安排。
