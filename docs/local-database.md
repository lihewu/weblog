# 本地数据库与后端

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
