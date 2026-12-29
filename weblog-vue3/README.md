# Weblog 前端

Vue 3、TypeScript、Vite 8、Vue Router 4、Pinia、Axios、Element Plus 和原生 CSS。使用 npm 及仓库锁文件，Node 版本要求见 [package.json](package.json)。缺少依赖时按[项目规范](../AGENTS.md)确认后安装。

## 开发与验证

在本目录使用已有依赖运行以下命令。

- `npm run dev` 启动 Vite，按终端输出的本机地址访问 `/admin/login`。
- `npm run type-check` 单独执行类型检查。
- `npm run build` 同时运行类型检查与生产构建，输出到 `dist/`。
- `npm run preview` 仅预览构建产物。开发代理只在 dev 模式生效。

PowerShell 可用 `npm.cmd`。需要 Vue DevTools 时，在启动开发服务器前将当前进程的 `WEBLOG_DEVTOOLS` 设为 `true`。仅在本机调试时启用。

## 路由与会话

| 地址 | 行为 |
|---|---|
| `/` | 公开博客首页开发前暂时进入登录页 |
| `/admin` | 转到受保护的后台首页 |
| `/admin/login` | 登录表单，已登录用户转到后台首页 |
| `/admin/dashboard` | 显示服务端返回的用户信息和退出入口 |
| 其他地址 | 404 页面 |

页面刷新后，路由守卫等待用户信息。只有服务端确认用户身份才显示后台内容。会话保存在内存中，浏览器负责管理服务端 Cookie。前端固定回到后台首页，不使用外部回跳地址。后端仍须独立鉴权。

## 认证接口约定（待阶段 C 联调）

开发服务器将同源 `/api/` 请求移除 `/api` 后发往 `http://127.0.0.1:8080`。后端启动方式见[项目规范第 3.2 节](../AGENTS.md)。统一响应含 `success`、`data`、`errorCode`、`message`，前端同时检查 HTTP 状态和业务结果。

| 浏览器请求 | 用途 |
|---|---|
| `GET /api/admin/user/info` | 读取 `id`、`username` 和 `nickname`，401 表示未登录 |
| `GET /api/admin/csrf` | 写操作前获取 `token`、`headerName`，当前接受 `X-CSRF-TOKEN` 或 `X-XSRF-TOKEN` |
| `POST /api/admin/login` | JSON 提交 `username` 和 `password`，成功后读取同一用户结构 |
| `POST /api/admin/logout` | 服务端注销会话，成功后清除前端状态 |

阶段 B 尚无真实认证服务。此时请求可能返回 404 或代理错误，不能通过登录进入后台。不得用本地登录标记或虚构用户代替联调。上线前还需配置同源 API 转发、前端历史路由回退和生产访问控制。
