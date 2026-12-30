# Weblog

运行在本机的个人博客。Vue 3 前端通过同源接口访问 Spring Boot，文章和账号保存在项目独立的 MySQL 8.4 实例中。

## Windows 一键使用

1. 双击根目录的 [start-weblog.cmd](start-weblog.cmd)，等窗口显示 **服务已就绪**。首次打包或后端源码有变化时会先离线运行全部 Maven 测试，期间请保留窗口。
2. 浏览器会自动打开[博客首页](http://127.0.0.1:5182/)。默认端口 5182 被占用时会顺延，**以启动窗口的前台和后台地址为准**。只关闭浏览器不会停止服务。重复双击可以重新打开。
3. **首次使用**时，保持服务运行，双击 [admin-weblog.cmd](admin-weblog.cmd)，选择 `1`。输入用户名、昵称和两次新密码，密码不会回显。至少 12 个字符，UTF-8 不超过 72 字节。没有默认账号。已建号请跳过这步。重置密码见[管理员说明](docs/admin.md)。
4. 打开[管理后台](http://127.0.0.1:5182/admin/login)，登录后点“写文章”。填写标题与 Markdown，文章地址留空可自动生成。选填摘要、封面、分类和标签。点击“保存草稿”，可在“文章管理”里重新打开。
5. 检查预览后点击“发布”并确认。刷新公开页即可看到文章。发布后的修改用“更新文章”提交，点“下架”会保留为草稿。这里的发布只影响当前本地站点。详细步骤见[写作说明](weblog-vue3/README.md)。
6. 先保存正在编辑的文章，再双击 [stop-weblog.cmd](stop-weblog.cmd)。也可在原启动窗口按 **Ctrl+C**，若 Windows 询问是否终止批处理，等待停机提示后按 **Y** 回车。重启时再次双击启动脚本。服务重启后要重新登录，已保存的数据仍在。

在根目录 PowerShell 也可分别运行 `.\start-weblog.cmd` 和 `.\stop-weblog.cmd`。备份请在项目数据库运行时执行 `node scripts/database.mjs backup`。保存好 `weblog-springboot/.tools/local/backups/` 中的 SQL 和同名校验文件，在受保护的独立介质保留副本，见[备份和恢复](docs/local-database.md)。

## 启动与排查

| 情况 | 处理 |
|---|---|
| 项目首次准备 | 需要 JDK 17、[要求版本的 Node.js](weblog-vue3/package.json)、npm、本地前端依赖、项目 Maven 3.9.16、离线缓存和已初始化的项目 MySQL。开发机已准备好。新副本按[项目规范](AGENTS.md)确认安装并阅读[数据库说明](docs/local-database.md)。脚本不会安装依赖、初始化或自动迁移数据库 |
| 端口 | 先核对项目 MySQL 的 `127.0.0.1:3307`、实例身份和迁移版本。后端固定为 `127.0.0.1:8080`，其他程序占用时停止启动并提示。检查原窗口，不要按端口强杀进程。启动时检查后端健康、前端页面和经代理读取文章 |
| 已有服务 | 联合脚本只关闭它启动的服务。同目录单独启动的前端或项目数据库可以复用，停止时会保留。独立前端需在它自己的窗口按 Ctrl+C，独立数据库确认无其他程序使用后执行 `node scripts/database.mjs stop`。原 MySQL 5.7 不参与启停 |
| 浏览器没打开或关掉了独立前端 | 复制窗口中的完整地址访问。若独立前端已退出，请先停止联合启动，再启动。不同端口保存的外观偏好各自独立 |
| 启动窗口意外关闭 | 先确认项目实例状态。独立运行的 MySQL 可能仍在，下一次启动会验证后复用。请勿删除数据目录或重复初始化。涉及迁移时先停写和备份 |
| 开发调试 | 先停止占用 JAR 的后端再手动构建。后端用 `node scripts/build-backend.mjs` 和 `node scripts/backend.mjs`，具体顺序见[数据库说明](docs/local-database.md)。启动脚本的专项检查使用 `node --test scripts/tests/*.test.mjs` |

## 仅启动前端

保留 [start-frontend.cmd](start-frontend.cmd)，使用 `npm.cmd --offline run dev:local`，可单独调试页面，读取文章和后台仍需后端。重复启动会复用本项目的快捷启动前端。手动 `npm run dev` 是独立进程。单独启动的服务窗口可按 Ctrl+C 或输入 `q` 后回车停止。请按窗口输出识别服务，部分 Windows Terminal 设置不会显示自定义标题。

## 部署准备

目前只在本机验证。数据库迁移、受限管理入口、HTTPS、Nginx 配置、备份与回退要求见[上线前清单](docs/deployment-preparation.md)。生产操作需要单独授权。不要把开发库或测试草稿上传到公网。

更多信息见[项目总览](PROJECT_SUMMARY.md)、[文章接口](docs/articles.md)和[工作日志](worklogs/README.md)。
