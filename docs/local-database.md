# 本地数据库与后端

日常使用推荐[一键启停](../README.md)。联合脚本只复用已经核验的项目实例或启动本地实例，不会自动初始化或迁移。以下分步操作适合首次准备、开发调试、测试及维护。

以下命令在仓库根目录的 PowerShell 运行。仅适用于项目本地 Windows 开发环境。需要现有 Node.js、JDK 17、后端 `.tools/` 下的 Maven 3.9.16 和项目仓库、已验签解压的 MySQL 8.4 LTS Windows x64 ZIP。脚本不下载或安装组件。

## 首次准备

- 项目程序目录为 `weblog-springboot/.tools/mysql-8.4/`，需有 `bin/mysqld.exe`、`bin/mysql.exe` 和 `bin/mysqldump.exe`。版本检查使用 `--no-defaults`，避免读取其他实例的配置。新安装按[项目规范](../AGENTS.md)单独确认。
- **本机已初始化，日常不要重新执行 init。** 只有全新副本在本地程序已就位、`.tools/local/` 与 `.tools/mysql-data/` 均不存在、3307 未占用时，才能执行 `node scripts/database.mjs init`。初始化中断时保留目录排查，禁止清空目录或多次初始化。
- [数据库脚本](../scripts/database.mjs)仅对上述新建目录设置当前 Windows 用户与 SYSTEM 权限。随机生成的数据库客户端配置保存在受限的 `.tools/local/`。应用口令与博客登录密码分开。不要复制、分享、提交该目录、数据目录或 SQL 备份。
- 端口固定为 `127.0.0.1:3307`。不注册服务，不使用 3306。服务禁用 X 协议、文件导入和本地二进制日志，要求加密连接。自签 CA 只适合本地使用。客户端脚本校验 CA，核对实例 UUID、数据目录、版本和端口。没有基于二进制日志的时间点恢复能力。

## 日常操作

```powershell
node scripts/database.mjs start
node scripts/database.mjs check
node scripts/build-backend.mjs
node scripts/backend.mjs
```

先逐条检查结果。`start` 对已验证的项目实例可重复执行。`check` 检查迁移、字符集、账号与双向跨库拒绝。`build-backend.mjs` 只给 Maven 子进程传入测试库口令，执行离线 `clean package` 和全部测试。`backend.mjs` 使用开发库和本机 8080，日常调试可在该前台窗口按 Ctrl+C 停止后端。确认已停止所有依赖这个实例的程序后，手动启动的数据库可用 `node scripts/database.mjs stop` 正常关闭。

| 环境 | 库与账号 | 子进程环境变量 | 目的 |
|---|---|---|---|
| dev | `weblog_dev` | `WEBLOG_DEV_DB_PASSWORD` | 本人实际写作 |
| test | `weblog_test` | `WEBLOG_TEST_DB_PASSWORD` | 自动化回归与虚构验收数据 |

开发、测试使用独立随机口令、`utf8mb4` 和固定东八区会话。Java 应用仅在业务表上拥有需要的读写权限，无建表或删库权限。测试配置只在测试类路径中。不要在个人环境全局设置数据源或 profile，也不要把密码放入命令行、前端或日志。

## 迁移与回退

1. 停止后端写入，保留当前代码版本和可运行包。运行 `node scripts/database.mjs backup`。完整开发库备份和校验值在 `weblog-springboot/.tools/local/backups/` 下，文件名用 UTC 时间。备份包含文章和密码哈希，仅供所有者保管。复制到受保护的独立介质，避免与磁盘一起丢失。
2. 检查 [SQL 目录](../weblog-springboot/db/migration/) 中待应用的增量。`node scripts/database.mjs migrate` 先测试库后开发库执行，`schema_migration` 登记文件名与规范化换行后的 SHA-256。不得修改已应用的脚本。已有脚本不会再次执行；历史不一致时停止。不要并发运行迁移。
3. 版本 001 建立管理员和文章两张业务表。文章使用唯一 slug、作者外键、发布时间约束、发布与更新时间索引及乐观版本号。原公开内容可用唯一来源键保留其历史身份。应用默认不自动执行 SQL。
4. MySQL DDL 可能隐式提交。失败时保持停写，检查已落地的表、迁移记录和备份。新增修复脚本，或将备份恢复到另一个隔离空库，核对结构、文章数、状态、原链接、账号和版本后，再由所有者决定是否切换。不能直接覆盖现有库。首次建库前没有博客业务数据，回退至无库版本时停止新服务并保留本地目录，使用上一个经验证的应用包。无需删除表。
5. 备份时使用 `mysqldump --single-transaction`，不包含实例账号授权、建库或删表语句。校验和只证明文件未变化，还应在隔离库进行恢复演练。生产切换、破坏性操作和数据删除均须单独授权。

## 原有文章和分类标签

- 版本 002 添加单级分类、标签和关联表。版本 003 只导入仓库中已经公开的三篇开发笔记，保留标题、摘要、地址、日期、封面、段落、代码和标签顺序。源数据精度到日，发布时间采用原日期东八区零点，同日倒序写入以保留原顺序。历史文章没有绑定虚构账号。
- 版本 004 增加分类、标签的启用标记和文章标签的有效标记，旧关联默认保留。运行账号只增加这三张表所需的 INSERT、UPDATE 权限。解绑保留历史关联行，旧程序不识别失效标记，回退时必须配套恢复迁移前备份并核对版本。
- [旧数据快照](../weblog-springboot/db/legacy/posts.ts)和[生成程序](../weblog-springboot/db/legacy/generate.mjs)用于对照。前端不打包这些正文。每条历史内容以固定 `source_key` 识别，存在则跳过，后续改文、改地址或下架不会因再导入而被撤销。若全新导入发现地址已被其他内容占用，唯一约束使导入失败并回滚，不覆盖已有文章。
- 变更前先备份。可先运行 `node scripts/database.mjs migrate-test` 单独迁移测试库，执行 `node scripts/build-backend.mjs`。通过后执行 `node scripts/database.mjs migrate` 补齐开发库并核对隔离。最后复查 `node scripts/database.mjs check`。请勿手工重复执行 DDL。
- 回退时保留当前库。如果需要恢复迁移前状态，请从迁移前的完整备份恢复至新的空库，并使用配套应用版本。注意将备份后新写的文章单独保留，以免回退时丢失。

## 备份验证和恢复

日常备份可在项目 MySQL 运行时执行 `node scripts/database.mjs backup`。此命令只导出开发库，不备份工具、服务器账号授权、外观偏好或测试库。运行时暂停结构变更。将生成的 .sql 和 .sha256 文件成对保存到加密的独立位置，定期核对能否读取。恢复管理员仍需要原密码或另行执行受控重置。

**本机恢复演练**使用 `node scripts/database.mjs rehearse`。关闭文章编辑与管理员操作，保留数据库运行。它只读取经过核对的本地开发库并生成新备份，核验校验值，然后创建带 UTC 时间的全新 `weblog_restore_…` 库，恢复六张表并核对迁移记录、建表结果、行数、内容校验与应用账号隔离。不接收外部文件、目标库或 SQL，不会切换应用。同名库会令导入中止。成功或失败都会保留已建演练库，演练前检查磁盘余量。演练库也含私有数据，谨慎保管，清理需单独确认。

**使用历史备份恢复**需按下列流程另行安排。演练命令验证的是当前新备份。请勿将历史文件直接灌入原库。

1. 暂停写入，记录当前代码、应用包、数据库迁移版本和备份时间。先备份当前状态，核实目标实例、恢复时间点和可接受的文章变动范围。
2. 仅使用来源可信的备份。在 PowerShell 中将 `$file` 指向选中的 SQL 文件，用 `(Get-FileHash -LiteralPath $file -Algorithm SHA256).Hash -eq (Get-Content -Raw -LiteralPath ($file + '.sha256')).Trim()` 比较。结果必须为 True。哈希不保证来源可信。检查 SQL 无切库、删表或跨库语句，不要用终端输出全文。
3. 在隔离实例上创建一个同字符集的全新空库。用只对该空库有恢复权限的账号和 MySQL 8.4 客户端，校验服务器身份，指定目标库，将原始 SQL 文件按字节作为标准输入。不要在 PowerShell 用 `Get-Content` 管道重新编码文章，不把口令写到命令行。
4. 核对表结构、外键、迁移文件校验值、文章数量与状态、代表性中文及表情、slug 和账号。使用相配套的应用副本验证登录、匿名隔离、阅读和写入。恢复后生成的新备份也要验证。若需切换，先取得目标及操作的明确授权，保留原库直至验收完成。
5. 备份时间之后的新文章不会自动合并。回退前单独保存增量并逐项比对，避免覆盖新数据。不要直接复制运行中的 MySQL 数据目录。

参考 MySQL 官方的[事务一致性备份](https://dev.mysql.com/doc/refman/8.4/en/mysqldump.html)、[恢复 SQL 格式备份](https://dev.mysql.com/doc/refman/8.4/en/reloading-sql-format-dumps.html)和[数据表校验](https://dev.mysql.com/doc/refman/8.4/en/checksum-table.html)。
