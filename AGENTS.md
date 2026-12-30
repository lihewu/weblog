# Weblog 项目开发与协作规范 V1.3

适用于本仓库全部代码与文档。Weblog 是前后端分离的个人博客，后端为 Spring Boot 多模块工程，前端使用 Vue 3、TypeScript 和 Vite。

## 1. 接手任务

1. 修改前依次读完本文件、[项目总览](PROJECT_SUMMARY.md) 和 [worklogs](worklogs/README.md) 中日期、序号最新的阶段日志，再读相关代码、配置与测试。同日无序号的旧日志按第一篇处理。续做任务还要读对应的交接记录。
2. 在根目录执行 `git status -sb`、`git diff`、`git diff --cached` 和 `git rev-parse HEAD`。记下分支、起点、已有暂存、未暂存及未跟踪文件。需要展开目录时用 `git status -uall`。
3. 按实际影响确定任务类型，写明范围、验收标准和验证方式。大任务先给简短计划，拆成可独立验收的阶段。只处理当前范围，其他发现记入遗留问题。
4. 本文件规定流程，项目总览提供背景，日志记录当时的事实。判断现状以实际代码、配置、Git 和本次验证为依据。发现矛盾时说明差异，并在相关修改中同步文档。待办和候选技术不代表授权。

## 2. 决策与权限

| 情形 | 行动 |
|---|---|
| 既定架构内的开发、修复、测试、文档维护、使用已有工具及依赖 | 在任务范围内自主完成，符合第 5 节后自动提交、双端推送 |
| 新增或升级依赖、改变默认环境、选定数据库、ORM、鉴权、路由、状态管理、请求库或 UI 库 | 说明影响与建议，先确认方案。安装另按下方规则执行 |
| 大规模重构、破坏接口兼容性、新建或切换开发分支 | 先确认范围、影响和恢复办法 |
| 连接或操作生产资源、部署、删除业务数据、执行破坏性 SQL、丢弃已有改动或改写 Git 历史 | 必须获得针对具体目标和操作的单独明确授权 |

**每次安装前必须取得用户手动明确确认。** 包括用安装程序、包管理器或脚本安装的软件、运行时、CLI、依赖和 Maven 插件。说明名称、安装方式、项目本地／用户级／系统级范围及完整目标路径。路径不可选或尚不确定时，先说明已知默认位置与限制。实际路径变化须重新确认。任务授权、技术选型、命令批准、自动批准或其他安装的确认均不能代替本次确认。优先使用已有依赖和离线缓存，缺包时不得自行下载安装。

沿用已确认且仍适用的技术方案。跨阶段的重要决策按需写到 `docs/decisions/NNNN-主题.md`（ADR），记录日期、背景、备选、用户确认的结论、理由和影响。首次需要时再建目录。需求变化或出现重大新风险时重新评估。

## 3. 执行与验收

**只读咨询、评审和方案讨论**仅分析并回复，不改文件、不写阶段日志、不提交或推送。

**写入任务**按以下顺序执行：

1. 明确验收标准 → 实现 → 验证 → 自审范围、安全和回归风险。
2. 按需更新项目总览、接口说明与决策记录，填写[阶段日志](worklogs/_TEMPLATE.md)，检查最终文档和差异。
3. 按第 5 节隔离提交、推送并核对两端 → 汇报结果。用户明确限制提交或推送时遵守限制。

### 3.1 按影响范围验证

| 任务 | 最低验收要求 |
|---|---|
| 纯文档 | 检查 Markdown、链接、路径、命令、示例、模板与现状的一致性。无需前后端构建 |
| 后端 | 运行全部 Maven 测试。新增功能和修复补充测试，验证正常、边界及异常路径，接口检查 HTTP 状态和响应体 |
| 前端 | 运行 `npm run build`，当前已含类型检查。如果脚本不再包含则另跑 `npm run type-check`。页面变更须用浏览器操作关键流程，按需检查移动端、加载、空数据、错误状态和控制台，必要时留脱敏截图 |
| 全栈、共享契约或同时影响两端的配置 | 执行两端验证并联调，检查请求、响应、错误处理及涉及的权限或持久化行为 |
| 数据迁移、生产及其他高风险操作 | 除适用检查外，确认目标、备份、迁移和回滚方案，在隔离环境验证，再按第 2 节授权范围执行 |

按实际影响合并适用行。构建成功不能替代功能验收。失败先定位、修复、重跑，不得删除或跳过测试、放宽断言来制造通过。历史报告不能充当本次结果。记录真实命令、结果、脱敏的失败关键输出和未验证原因。必要验证未通过或受阻时，保留现场并交接，除非用户明确接受具体例外，否则不提交、不推送。

### 3.2 本机常用命令

Windows PowerShell，分别在对应子目录运行。后端使用 JDK 17 和 Java 17 编译目标，Node 版本要求见 [package.json](weblog-vue3/package.json)。`.tools/` 和 `node_modules/` 未入库，缺失时遵守第 2 节。

本地体验可用根目录 [start-weblog.cmd](start-weblog.cmd) 和 [stop-weblog.cmd](stop-weblog.cmd)，作用范围见 [README](README.md)。复用打包产物不等于本次验收已运行测试。修改启停脚本时增加 `node --test scripts/tests/*.test.mjs` 和实际 Windows 验证。重新打包前先正常关闭占用 JAR 的自有后端。

后端 `weblog-springboot/` 使用项目本地缓存，默认 `dev`，Spring 测试显式使用 `@ActiveProfiles("test")`。本地开发和集成测试需要独立的 MySQL 8.4 及已迁移的分库账号。详见[本地数据库说明](docs/local-database.md)。在仓库根目录逐条运行，先检查上一条成功。

```powershell
node scripts/database.mjs start
node scripts/database.mjs check
node scripts/build-backend.mjs
node scripts/backend.mjs
```

构建入口清理子进程的 profile、日志等外部覆盖，仅注入测试库环境变量，使用项目 Maven 离线执行 `clean package` 和全部测试。开发入口单独传入开发库环境变量。不能用生产资源或开发库跑集成测试，不因缺少数据库跳过用例。仅在全新、已获授权的环境按说明初始化数据库。`node scripts/database.mjs rehearse` 会生成新备份并保留一个新演练库，只在需要验证恢复且暂停写入时按说明使用。访问 `http://127.0.0.1:8080/doc.html`，从左上角分组切换至 `weblog-web` 查看 `POST /test`。涉及文档组件升级时，用浏览器检查资源、中文界面和两个分组。

前端 `weblog-vue3/`，按需执行 `npm run dev`、`npm run type-check`、`npm run build`。PowerShell 如限制脚本执行，可使用 `npm.cmd`。前端修改同时执行 `node --test tests/*.test.mjs`。

## 4. 编码与数据安全

### 4.1 后端

- 使用 Java 17 语法和 API。父工程设置 `java.version=17`，由 Spring Boot 父 POM 设置编译器 `release`。模块坐标统一为 `com.lihewu`，子模块优先继承父 POM 的 `groupId`。包前缀为 `com.lihewu.weblogweb`、`com.lihewu.weblogmodulecommon`、`com.lihewu.weblogmoduleadmin`。
- JSON 接口响应体统一为 `Response<T>`，可用 `ResponseEntity<Response<T>>` 控制 HTTP 状态。异常码集中在 `ResponseCodeEnum`。业务异常由 `GlobalExceptionHandler` 统一映射，新增异常时检查已有处理器能否覆盖，必要时补齐处理和测试。禁止在各 Controller 重复拼装错误响应。
- Controller 加 `@Tag`，方法加 `@Operation`。请求使用 `@Validated` 与 Jakarta Validation（`jakarta.validation`）校验，错误信息用中文。时间类型用 `java.time`，格式化交给 `JacksonConfig`。
- 使用 Jackson 3 的 `tools.jackson` 数据绑定和核心 API，注解仍用 `com.fasterxml.jackson.annotation`。保持接口与 `JsonUtil` 的日期规则一致。升级时核对可执行 JAR 内的实际版本及时间读写结果。
- 数据访问复用 common 的 MyBatis-Plus Mapper。禁止打印 SQL 绑定参数或结果、将凭据实体直接用作响应。数据库变更按 `weblog-springboot/db/migration/VNNN__name.sql` 追加，先备份，先测后开发，保留已执行脚本和校验值。
- 按环境配置 `application-{profile}.yml`。优先使用 Spring Boot BOM，未托管的版本由父 POM 统一管理，子模块不重复声明，不擅自覆盖 Spring Boot 管理版本。测试放在 `weblog-web/src/test`。

### 4.2 前端

- Vue 3 使用 `<script setup lang="ts">` 与 Composition API。保持严格类型检查及 `noUncheckedIndexedAccess`，别名 `@/` 指向 `src/`。
- Markdown 预览与阅读共用 `MarkdownContent.vue`。过滤后才允许插入 DOM，过滤失败降级为纯文本。禁止直接渲染原始 HTML 或将草稿写入公开静态目录。
- 请求统一通过封装层处理后端 `Response<T>`，同步检查 HTTP 状态、业务错误和页面反馈。新库选型与安装遵守第 2 节。

### 4.3 通用与安全

- 先读后改，保持改动聚焦，不编造文件、接口或依赖。使用 UTF-8，通常用 LF，`.cmd` 用 CRLF。禁止硬编码本机绝对路径、账号、密码或密钥。
- 后端用 `@Slf4j`，不用 `System.out.println`。关键写操作应记录可追踪的操作信息。`@ApiOperationLog` 仅记录静态描述、方法、耗时、异常类型和 TraceId。禁止输出原始入参、响应、凭据及含敏感值的异常信息。自定义校验消息不得拼接用户输入。
- 代码、日志、文档、截图和交付输出不得泄露凭据、Token、Cookie 或个人敏感数据。测试使用隔离资源和虚构数据。数据库结构变更附迁移脚本与回滚方案，`DROP`、`TRUNCATE` 等按第 2 节单独授权。

## 5. Git 与交付

### 5.1 保护工作区

- 默认在 `master` 小步提交。使用已确认的功能分支时只处理该分支。提交前核对当前分支、HEAD 与第 1 节记录，发现意外变化先重新检查范围。
- 保留用户及其他 Agent 的改动，不擅自覆盖、撤销、暂存、隐藏或提交。按明确路径或差异块暂存，禁止 `git add .`、`git add -A` 和 `git commit -a`。
- 提交前复查 `git status -sb`、`git diff`、`git diff --cached` 及本次差异的 `--check` 结果。已有无关暂存时，若目标文件全部内容均属本次任务，可先按路径预览，再用 `git commit --only -m "..." -- <本次路径>`。该命令取工作区整份文件，混有他人修改时须另行隔离，不能安全拆分则暂停提交。
- 提交正式文档和 `worklogs/*.md`。排除运行日志、`*.log`、`target/`、`node_modules/`、`dist/`、`.idea/`、`.tools/`、临时文件、密钥和 `.env`。
- 一个提交一件事。格式为 `<type>(<scope>): <中文简述>`，类型可用 `feat/fix/docs/refactor/test/chore/style`，范围可用 `web/admin/common/vue3/docs`。示例 `feat(admin): 新增文章分类接口`。

### 5.2 双端推送与核验

验收通过或获准具体例外、范围与安全检查通过后提交。核对 `git show --stat HEAD`、工作区和 `git remote -v`。推送前分别查远端分支与待推提交，确认只包含获准提交。发现分叉、无关未推提交、分支不明或地址异常时先处理风险。

| 远端 | 预期地址 |
|---|---|
| gitee | `git@gitee.com:lihang828/weblog.git` |
| github | `git@github.com:lihewu/weblog.git` |

PowerShell 示例，核对分支和提交后逐条执行，分别检查退出码：

```powershell
$branch = git branch --show-current
if (-not $branch) { throw '当前未处于本地分支' }
$commit = git rev-parse HEAD
git push gitee "HEAD:refs/heads/$branch"
git push github "HEAD:refs/heads/$branch"
git ls-remote --exit-code gitee "refs/heads/$branch"
git ls-remote --exit-code github "refs/heads/$branch"
```

两端返回的完整哈希必须均等于 `$commit`，且本地 HEAD 未变。仅凭 `git status` 或本地远端跟踪引用不能确认同步。失败时排查并重试受影响的一端，禁止用强推覆盖冲突，不删除或改名远端。单端成功或无法核实时明确报告各端结果、原因与恢复步骤，不能宣称交付完成。

交付回复列明变更范围、验证结果与例外、分支和提交哈希、两端核验结果及遗留风险。无需为回填哈希或推送状态再提交一次日志。

## 6. 交接与文档维护

- [项目总览](PROJECT_SUMMARY.md) 随结构、技术栈、能力和待办变化更新。按[日志规范](worklogs/README.md)记录本阶段，保留历史事实。需要新增模块级规范时只写该模块的补充规则。
- 多人或多 Agent 同时工作时，先明确文件范围、共享接口和负责整合提交的人。优先使用独立工作区，按需使用 Git worktree，避免并发写同一文件或共用暂存区。
- 写入任务中断时记录目标、基线、已做与未做、验证、未提交文件归属、待确认项及下一步。接手时重新核查现场。若尚未获准写入，在回复中交接即可。
