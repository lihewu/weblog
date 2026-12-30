# Weblog 前端

Vue 3、TypeScript、Vite 8、Vue Router 4、Pinia、Axios、Element Plus 和原生 CSS。使用 npm 及仓库锁文件，Node 版本要求见 [package.json](package.json)。缺少依赖时按[项目规范](../AGENTS.md)确认后安装。

## 开发与验证

Windows 可直接双击根目录的 [start-frontend.cmd](../start-frontend.cmd)，或在本目录执行 `npm.cmd run dev:local`。优先使用 `http://127.0.0.1:5182/`，端口占用时自动顺延。默认浏览器在服务就绪后打开。重复启动会复用同一项目目录的快捷启动实例。保留原服务窗口，按 Ctrl+C 停止，详见[根目录启动说明](../README.md)。

在本目录使用已有依赖运行以下命令。

- `npm run dev` 启动 Vite，按终端输出的本机地址访问 `/` 或 `/admin/login`。公开页面无需启动后端。
- `node --test tests/journal.test.mjs` 使用 Node 内置测试运行器检查公开内容、搜索、筛选、外观和日历逻辑。
- `npm run type-check` 单独执行类型检查。
- `npm run build` 同时运行类型检查与生产构建，输出到 `dist/`。
- `npm run preview` 仅预览构建产物。开发代理只在 dev 模式生效。

PowerShell 可用 `npm.cmd`。需要 Vue DevTools 时，在启动开发服务器前将当前进程的 `WEBLOG_DEVTOOLS` 设为 `true`。仅在本机调试时启用。

## 路由与会话

| 地址 | 行为 |
|---|---|
| `/` | 个人问候、最新文章、时钟日历、分类标签及壁纸入口 |
| `/articles` | 全部文章，可在查询参数中组合 `category` 和 `tag`，例如 `/articles?category=前端开发&tag=CSS` |
| `/articles/:slug` | 文章详情、阅读背景、复制代码、相邻文章导航，桌面显示目录。缺失文章显示 404 |
| `/archives`、`/about` | 按年月归档、个人介绍与源码链接 |
| `/admin` | 转到受保护的后台首页 |
| `/admin/login` | 登录表单，已登录用户转到后台首页 |
| `/admin/dashboard` | 显示服务端返回的用户信息和退出入口 |
| 其他地址 | 404 页面 |

访问后台入口、登录页和后台首页时，路由守卫等待用户信息。只有服务端确认用户身份才显示后台内容。会话保存在内存中，浏览器负责管理服务端 Cookie。前端固定回到后台首页，不使用外部回跳地址。后端仍须独立鉴权。

## 公开内容与外观

- [公开文章](src/journal/posts.ts)按日期倒序维护，地址使用唯一的 `slug`。文章日期对应开发笔记所记录的工作日期。封面取自[本地图片映射](src/journal/pictures.ts)。正文使用结构化段落与代码文本，尚未接入 Markdown 编辑器和内容服务。**所有静态内容随构建产物公开，禁止写入草稿、私密文章或凭据。**
- 在公开页点搜索或按 Ctrl+K / Cmd+K，空格分隔的关键词同时匹配标题、分类、标签、摘要、正文及代码。用上下键选中，Enter 打开，Esc 关闭。搜索范围仅含上述公开文章。
- 在导航栏切换亮暗或打开外观设置。春暖、秋实分别默认使用海风来信、秋日车站，深夜默认使用月下海岸，另有星湖夜话。可在当前主题的壁纸中选择、手动换图，也可开启刷新随机。卡片透明度范围 0%～40%，首页背景模糊度 0～24 px。阅读页支持自动虚化与纯色两种背景。
- 访客偏好单独写入浏览器 `localStorage` 的 `weblog.appearance.v1`。无效值按字段回退，存储受限时当次仍可使用。恢复默认可重置这些设置。偏好不含登录信息，也不改变其他访客的页面。
- 壁纸、头像、日历插画与封面使用内置 imagegen 原创插画的 [WebP 版本](src/assets/journal/)。未启用壁纸上传、管理员布局配置、统计和项目页热力图。

## 认证接口约定（待阶段 C 联调）

开发服务器将同源 `/api/` 请求移除 `/api` 后发往 `http://127.0.0.1:8080`。后端启动方式见[项目规范第 3.2 节](../AGENTS.md)。统一响应含 `success`、`data`、`errorCode`、`message`，前端同时检查 HTTP 状态和业务结果。

| 浏览器请求 | 用途 |
|---|---|
| `GET /api/admin/user/info` | 读取 `id`、`username` 和 `nickname`，401 表示未登录 |
| `GET /api/admin/csrf` | 写操作前获取 `token`、`headerName`，当前接受 `X-CSRF-TOKEN` 或 `X-XSRF-TOKEN` |
| `POST /api/admin/login` | JSON 提交 `username` 和 `password`，成功后读取同一用户结构 |
| `POST /api/admin/logout` | 服务端注销会话，成功后清除前端状态 |

阶段 B 尚无真实认证服务。此时请求可能返回 404 或代理错误，不能通过登录进入后台。不得用本地登录标记或虚构用户代替联调。上线前还需配置同源 API 转发、前端历史路由回退和生产访问控制。
