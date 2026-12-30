# Weblog

个人博客，前端使用 Vue 3 和 Vite，后端使用 Spring Boot。文章与管理后台使用真实 MySQL 数据，请先按[后端与数据库说明](docs/local-database.md)启动本地服务。

## Windows 本地启动

1. 在项目根目录双击 [start-frontend.cmd](start-frontend.cmd)。也可以在根目录的 PowerShell 中执行 `.\start-frontend.cmd`。
2. 等待默认浏览器打开 [http://127.0.0.1:5182/](http://127.0.0.1:5182/)。如果端口已占用，Vite 会尝试后续端口，**以服务窗口显示的实际地址为准**。服务仅监听本机。
3. 保留显示 **[Weblog] 前端已启动** 和访问地址的终端窗口。部分 Windows Terminal 配置会保留默认标签标题，请按窗口内的输出识别。关闭浏览器标签页后，可以再次双击脚本打开首页。原窗口仍在启动时请等待，它会在就绪后打开页面。
4. 停止时切回原服务窗口，按 **Ctrl+C**。如果提示是否终止批处理，按 **Y** 并回车。也可在 Vite 交互窗口输入 `q` 并回车。

### 环境与排查

- 需要 PATH 中已有 `node.exe` 和 `npm.cmd`，Node 版本需满足 [package.json](weblog-vue3/package.json) 的 `engines.node`。项目本地依赖应已放在 `weblog-vue3/node_modules/`。
- 脚本相对自身定位前端，使用 `npm.cmd --offline run dev:local`。缺少工具、依赖或入口文件时会说明原因并等待按键。脚本不安装软件或依赖。新增安装按[项目规范](AGENTS.md)单独确认。
- 同一项目目录通过该脚本或 `dev:local` 启动的实例会复用。手动运行的 `npm run dev` 和其他程序独立运行，脚本不会停止它们。端口不同，浏览器保存的外观偏好也各自独立。
- 若浏览器未自动打开，复制窗口中的完整地址访问。后台登录需要同时运行本地数据库和后端。

## 管理员

后台使用独立数据库与服务端会话。先看[数据库和后端启动说明](docs/local-database.md)，再双击 [admin-weblog.cmd](admin-weblog.cmd) 设置首位管理员，登录地址为 [管理后台](http://127.0.0.1:5182/admin/login)。详见[管理员说明](docs/admin.md)。

登录后选择“写文章”，可手动保存草稿、预览、发布和下架。已发布内容在前台刷新后可见。[写作指引](weblog-vue3/README.md)包含常用操作和失败处理。

## 启动入口

| 用途 | 根目录入口 | 说明 |
|---|---|---|
| 前端 | [start-frontend.cmd](start-frontend.cmd) | 已可用。其他系统可在 `weblog-vue3/` 使用 `npm run dev` |
| 后端 | 预留 `start-backend.cmd` | 尚未实现，当前按[后端本地运行说明](AGENTS.md#32-本机常用命令)操作 |
| 前后端联合 | 预留 `start-all.cmd` | 尚未实现，当前分别启动前端和后端 |

更多信息见[前端说明](weblog-vue3/README.md)、[项目总览](PROJECT_SUMMARY.md)和[工作日志](worklogs/README.md)。
