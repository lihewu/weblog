# 管理员使用与会话安全

## 第一次设置

1. 先运行 [start-weblog.cmd](../start-weblog.cmd) 等待就绪，或按[数据库说明](local-database.md)手动启动实例并打包。本机开发库不预置账号。操作使用当前 Windows 用户的私有数据库配置。
2. 双击项目根目录的 [admin-weblog.cmd](../admin-weblog.cmd)，选择 **1** 并回车。也可在交互式终端运行 `node scripts/admin.mjs init`。
3. 输入用户名和昵称。用户名使用 3～48 个英文字母、数字、点、短横线或下划线，昵称最多 60 个字符，直接回车沿用用户名。两次输入相同的新密码，屏幕不显示输入内容。使用独立长密码，至少 12 个字符，UTF-8 编码不超过 72 字节。请把登录凭据保存在自己的密码管理器里。
4. 看到成功提示后，从前端实际地址进入 [管理员登录](http://127.0.0.1:5182/admin/login)。请始终使用同一个主机名。接口位于同源 `/api/` 下。不要向其他人发送密码、截图或客户端配置。

## 重置与退出

- 入口选择 **2**，或运行 `node scripts/admin.mjs reset`。输入原用户名，按提示输入 `RESET`，再输入两次新密码。账号已存在时初始化操作会拒绝覆盖。重置只更换对应账号的密码并增加会话版本，不解除停用，也不影响文章。
- 后台使用“退出登录”注销会话。管理员重置密码、账号停用或服务重启也会让旧会话失效。空闲超时为 30 分钟。登录失败请检查输入，5 分钟内连续失败 5 次后暂停尝试，等待满 5 分钟。
- 管理员脚本通过匿名管道调用专用非 Web 命令。没有公开注册或重置接口。能读取本地私有配置的 Windows 用户具有重置能力，请保护系统账号及本地备份。

## 接口与边界

| 前端路径 | 结果 |
|---|---|
| `GET /api/admin/csrf` | 获取当前会话的令牌与请求头名。写入前重新获取，登录、退出时轮换 |
| `POST /api/admin/login` | 校验 JSON、登录限制和 BCrypt，成功后更换会话 ID，仅返回管理员 ID、用户名和昵称 |
| `GET /api/admin/user/info` | 从服务端恢复当前身份，验证账号状态和会话版本 |
| `POST /api/admin/logout` | 注销会话、令牌和会话 Cookie |

统一使用 `Response<T>`。HTTP 401 为未登录或凭据无效，403 为权限或 CSRF 拒绝，429 为限流，400 为参数或格式错误。错误响应和日志不显示真实认证数据。Session Cookie 仅用于 HTTP，SameSite 为 Lax，生产配置启用 Secure。登录态不写入 localStorage。

当前限流按账号和直连来源分别计数，限于单进程内存，重启清空。开发代理后来源可能相同。生产需在可信反向代理限源、验证来源策略并使用 HTTPS。当前不信任客户端自行声明的转发地址。安全实现参考 Spring Security 的[会话持久化](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html)、[CSRF 生命周期](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)和[注销处理](https://docs.spring.io/spring-security/reference/servlet/authentication/logout.html)。
