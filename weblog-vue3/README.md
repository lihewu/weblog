# Weblog 前端

Vue 3、TypeScript、Vite 8、Vue Router 4、Pinia、Axios、Element Plus 和原生 CSS。使用 npm 及仓库锁文件，Node 版本要求见 [package.json](package.json)。缺少依赖时按[项目规范](../AGENTS.md)确认后安装。

## 开发与验证

体验完整写作和阅读流程时，优先使用根目录的 [start-weblog.cmd](../start-weblog.cmd)，退出用 [stop-weblog.cmd](../stop-weblog.cmd)。

只调试前端时，Windows 可直接双击根目录的 [start-frontend.cmd](../start-frontend.cmd)，或在本目录执行 `npm.cmd run dev:local`。优先使用 `http://127.0.0.1:5182/`，端口占用时自动顺延。默认浏览器在服务就绪后打开。重复启动会复用同一项目目录的快捷启动实例。保留原服务窗口，按 Ctrl+C 停止，详见[根目录启动说明](../README.md)。

在本目录使用已有依赖运行以下命令。

- `npm run dev` 启动 Vite，按终端输出的本机地址访问 `/` 或 `/admin/login`。读取公开文章和使用后台都需要同时启动数据库和后端。
- `node --test tests/*.test.mjs` 使用 Node 内置测试运行器检查公开内容、搜索、筛选、外观和日历逻辑。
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
| `/admin/dashboard` | 当前管理员、文章数量、最近编辑与退出入口 |
| `/admin/articles` | 标题搜索、草稿或已发布筛选、分页与编辑入口 |
| `/admin/articles/new`、`/admin/articles/:id/edit` | 写作、预览、保存、发布、更新和下架 |
| `/admin/topics` | 分类和标签的新建、改名、篇数、停用与恢复 |
| 其他地址 | 404 页面 |

访问后台入口、登录页和后台首页时，路由守卫等待用户信息。只有服务端确认用户身份才显示后台内容。会话保存在内存中，浏览器负责管理服务端 Cookie。从任一受保护页面跳到登录页后，成功登录固定进入工作台，不使用外部回跳地址。后端仍须独立鉴权。

## 在线写作

1. 打开工作台的“写文章”。填写标题，文章地址可留空自动生成。选填摘要，选择站内封面。可选一个分类和最多十个标签。需要新项目时，在“管理分类与标签”新标签页创建，返回编辑器点击“刷新选项”。只要仍有关联文章（含草稿）就不能停用。
2. 输入 Markdown。可以分栏预览，也可在窄屏切换编辑与预览。原生 HTML 按文字显示，外链图片不会直接加载。仅保留允许的元素、属性和链接。代码块支持复制。
3. 点击“保存草稿”或按 Ctrl+S。第一次保存后地址会切换至带 ID 的编辑页。刷新或从文章列表重新进入可继续写。离开未保存页面时会提示确认。
4. 确认正文后点击“发布”。已发布文章使用“更新文章”或 Ctrl+S 直接更新。下架会保留为草稿。旧版本保存冲突时，请先保留输入，在新标签页打开最新版核对。会话失效时可在新标签页重新登录，再回原页保存。
5. 具体字段与状态见[文章 API](../docs/articles.md)。发布或更新后刷新首页即可阅读，下架后原链接显示 404。

## 公开内容与外观

- [公开读取 API](src/api/journal.ts) 提供首页、文章索引、详情、归档、搜索、相邻文章和分类标签。只使用后端结果，网络异常可重试。封面取自[本地图片映射](src/journal/pictures.ts)。Markdown 与编辑预览使用同一个[过滤及渲染组件](src/components/MarkdownContent.vue)。旧内容见[迁移说明](../docs/local-database.md)。
- 在公开页点搜索或按 Ctrl+K / Cmd+K，空格分隔的关键词同时匹配标题、分类、标签、摘要、正文及代码。用上下键选中，Enter 打开，Esc 关闭。搜索只包含已发布文章，超过 20 条可进入列表分页。
- 在导航栏切换亮暗或打开外观设置。春暖、秋实分别默认使用海风来信、秋日车站，深夜默认使用月下海岸，另有星湖夜话。可在当前主题的壁纸中选择、手动换图，也可开启刷新随机。卡片透明度范围 0%～40%，首页背景模糊度 0～24 px。阅读页支持自动虚化与纯色两种背景。
- 访客偏好单独写入浏览器 `localStorage` 的 `weblog.appearance.v1`。无效值按字段回退，存储受限时当次仍可使用。恢复默认可重置这些设置。偏好不含登录信息，也不改变其他访客的页面。
- 壁纸、头像、日历插画与封面使用内置 imagegen 原创插画的 [WebP 版本](src/assets/journal/)。未启用壁纸上传、管理员布局配置、统计和项目页热力图。

## 认证接口约定

开发服务器将同源 `/api/` 请求移除 `/api` 后发往 `http://127.0.0.1:8080`。后端启动方式见[项目规范第 3.2 节](../AGENTS.md)。统一响应含 `success`、`data`、`errorCode`、`message`，前端同时检查 HTTP 状态和业务结果。

| 浏览器请求 | 用途 |
|---|---|
| `GET /api/admin/user/info` | 读取 `id`、`username` 和 `nickname`，401 表示未登录 |
| `GET /api/admin/csrf` | 写操作前获取 `token`、`headerName`，当前接受 `X-CSRF-TOKEN` 或 `X-XSRF-TOKEN` |
| `POST /api/admin/login` | JSON 提交 `username` 和 `password`，成功后读取同一用户结构 |
| `POST /api/admin/logout` | 服务端注销会话，成功后清除前端状态 |

真实会话已经联调。管理员初始化、重置、空闲过期及登录限制见[管理员说明](../docs/admin.md)。生产环境仍需 HTTPS、同源转发、历史路由回退和入口访问控制。
