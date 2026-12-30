# 从本机博客到上线前验收

**当前仅完成本地运行和恢复演练。** 没有准备生产凭据、连接服务器、申请证书、改动 DNS 或上传任何文件。以下内容是供后续单独授权和演练的参考。不要将开发库、测试稿、Windows 脚本、.tools 或本地会话复制到公网。

## 1. 发布包的来源

- 选定已经在两端核对的同一提交，记录完整哈希、Java 发行版和补丁、数据库迁移版本、前后端产物的 SHA-256。先保留上一版可运行的 JAR、完整静态文件、配置清单和可恢复备份。
- 当前基线为 JDK 17、Spring Boot 4.2.1、Maven 3.9.16、MyBatis-Plus 3.5.19、MySQL 8.4 LTS 和 Connector/J 26.10.0。前端使用 Vue 3、Vite 8 及锁文件，验证环境 Node 24.15.0 和 npm 11.12.1。版本约束见 [package.json](../weblog-vue3/package.json)。上线前按所选发行方的[安全公告](https://www.oracle.com/security-alerts/)及支持周期复核补丁，尤其是本机 JDK 17.0.12。新装或升级须单独确认。
- 在干净构建环境准备已确认的依赖和隔离测试库。当前 Windows 项目先按[本地说明](local-database.md)完成测试库迁移，关闭占用旧 JAR 的后端，再从根目录执行 `node scripts/build-backend.mjs`。它离线清理、完整测试并打包。交付 `weblog-springboot/weblog-web/target/weblog-web-0.0.1-SNAPSHOT.jar`，不选 .original。非 Windows 环境需单独配置 Maven 和测试账号。
- 在 `weblog-vue3/` 运行 `node --test tests/*.test.mjs` 和 `npm.cmd --offline run build`。只发布 `dist/`，不运行开发服务器。构建产物不应含服务端凭据。参阅 [Vite 构建说明](https://vite.dev/guide/build.html)。

## 2. 数据与账号边界

1. 准备仅受信网络可连接的独立 MySQL 8.4 LTS，采用 InnoDB、utf8mb4、utf8mb4_0900_ai_ci 和东八区业务时间。启用要求验证身份的 TLS，明确时区、磁盘告警、慢查询与备份策略。不要复用本机 3306、3307 或 .cnf。
2. 管理员单独准备空库、迁移账号及最小权限应用账号。按[迁移目录](../weblog-springboot/db/migration/)顺序审核 V001～V004，参照 [database.mjs](../scripts/database.mjs) 创建并记录 schema_migration，校验规范化 LF 后的 SHA-256。仅在隔离副本试跑。DDL 可能隐式提交。应用不会自动建表。Windows 脚本固定为本机实例，不能用来操作生产。
3. V003 包含三篇既有公开文章，导入会标记为已发布。正式执行前由所有者核准内容和来源。若不希望导入，先制定经过测试的空站初始化方案，不能擅改已执行的迁移或伪造记录。迁移程序不得导入测试库。新文章需由所有者逐篇确认发布。
4. 应用账号仅对 admin_user、article、category、tag、article_tag 拥有 SELECT、INSERT、UPDATE。禁止 DDL、服务器管理、备份和跨库权限。迁移与备份另用受限账号。
5. 本机首位管理员见[初始化说明](admin.md)。正式环境应使用相同 JAR 的非 Web `admin-init` 入口，由目标机器受限的一次性运维程序通过匿名管道按行提供用户名、昵称和密码。新密码由所有者在安全终端隐藏输入。禁止命令行明文、写入历史、示例口令和开放注册。生产执行入口、备份恢复后的重置方式及权限仍须独立演练。开发脚本固定指向 dev。

## 3. 运行环境清单

仅通过目标主机的受控配置或密钥管理注入。下表不包含真实凭据。不要把私有值传给前端、打印全部变量或提交 .env。参考 Spring Boot 的[外部配置](https://docs.spring.io/spring-boot/reference/features/external-config.html)与[环境选择](https://docs.spring.io/spring-boot/reference/features/profiles.html)。

| 变量 | 目标或约束 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | 仅 `prod`。不能与 dev 或 test 同时使用 |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://db.example.invalid:3306/weblog?sslMode=VERIFY_IDENTITY&connectionTimeZone=%2B08:00&forceConnectionTimeZoneToSession=true&allowLoadLocalInfile=false` 为格式示例。使用证书覆盖的 DNS 名称和受信 CA，见 [Connector/J 安全属性](https://dev.mysql.com/doc/connector-j/en/connector-j-connp-props-security.html) |
| `SPRING_DATASOURCE_USERNAME`、`SPRING_DATASOURCE_PASSWORD` | 独立应用身份及其密钥，私有注入。不要把密码拼进 JDBC URL |
| `SERVER_ADDRESS`、`SERVER_PORT` | 与代理同机时分别为 `127.0.0.1`、`8080`。仅代理可达 |
| `WEBLOG_LOG_DIR` | 仅服务账号可写、受控运维可读的日志目录，位于网站静态根目录之外。另核对轮转与空间 |

由受限系统账号运行 `java -jar` 和选定 JAR，交给主机的进程管理器。不要使用本机 dev 启动入口。后台保持 HttpOnly、SameSite=Lax、Secure、30 分钟空闲超时、CSRF 和会话轮换。当前 Session 与限流均在单进程，重启需重新登录。代理使应用看到的直连来源可能相同，需要先验证管理入口限源和登录频率控制。不要直接信任客户端的转发头。

## 4. Nginx 同源参考

以下示例放在 http 上下文，采用独立主机名及站点根路径。域名、文件路径和证书均为占位。管理入口默认全部拒绝。正式演练时只在两个管理位置同时加入经过核准的 VPN 出口或可信源的 allow 规则，置于 deny all 之前。若前面还有负载均衡或 CDN，必须先验证真实来源链和源站旁路隔离。不得为方便调试向公网开放后台。

```nginx
log_format weblog '$time_iso8601 $request_method $status $request_time';

server {
    listen 80;
    server_name blog.example.invalid;
    access_log /var/log/nginx/weblog-access.log weblog;
    return 308 https://blog.example.invalid$request_uri;
}

server {
    listen 443 ssl;
    server_name blog.example.invalid;
    ssl_certificate     /etc/nginx/weblog/fullchain.pem;
    ssl_certificate_key /etc/nginx/weblog/privkey.pem;
    ssl_protocols TLSv1.2 TLSv1.3;

    root /srv/weblog/current/dist;
    access_log /var/log/nginx/weblog-access.log weblog;
    client_max_body_size 2m;
    proxy_set_header Host $host;
    proxy_set_header X-Forwarded-Proto $scheme;
    proxy_set_header X-Forwarded-For $remote_addr;
    proxy_set_header Forwarded "";
    proxy_cache off;

    location = /api/articles {
        limit_except GET { deny all; }
        proxy_pass http://127.0.0.1:8080/articles;
    }
    location ^~ /api/articles/ {
        limit_except GET { deny all; }
        proxy_pass http://127.0.0.1:8080/articles/;
    }
    location ^~ /api/admin/ {
        # allow 192.0.2.10/32;
        deny all;
        proxy_pass http://127.0.0.1:8080/admin/;
    }
    location = /api { return 404; }
    location /api/ { return 404; }

    location ~* ^/admin(?:/|$) {
        # allow 192.0.2.10/32;
        deny all;
        try_files $uri /index.html;
    }
    location ~* ^/(?:actuator|test|doc\.html|v3/api-docs|swagger-ui|webjars)(?:/|$) {
        return 404;
    }
    location ^~ /assets/ { try_files $uri =404; }
    location = /index.html { add_header Cache-Control "no-cache"; }
    location / { try_files $uri $uri/ /index.html; }
}
```

代理将 `/api/articles/...` 和 `/api/admin/...` 分别映射为后端的 `/articles/...` 和 `/admin/...`，保留查询和真实 HTTP 状态。不要把未知接口回退到首页。禁止缓存管理请求、Cookie 和文章 API，确保下架后刷新立即生效。错误日志另行控制权限、保留期和脱敏。参考 [Nginx 代理路径](https://nginx.org/en/docs/http/ngx_http_proxy_module.html#proxy_pass)、[访问控制](https://nginx.org/en/docs/http/ngx_http_access_module.html)、[TLS](https://nginx.org/en/docs/http/ngx_http_ssl_module.html)和 [Vue Router 历史路由回退](https://router.vuejs.org/guide/essentials/history-mode.html)。

## 5. 上线前验收、备份和回退

- [ ] 获得具体生产主机、库、内容范围和操作的单独授权。完成域名、证书、续期告警、防火墙、SSH 与服务账号隔离。验证数据库、后端、文档、调试和运维端点都不能从公网直连。
- [ ] 在隔离演练站替换示例并运行 `nginx -t`。检查 HTTP 跳转、证书链、主机名、TLS、静态资源和直接刷新详情页。用受信与非受信网络分别测试后台网页、登录、CSRF 和所有管理 API。验证 401、403、404、409、429，检查浏览器 Cookie 及日志无原始请求体、Cookie 或口令。
- [ ] 在隔离数据库恢复最近一份备份并验证登录、草稿、发布、搜索、归档、更新、下架、重启。按[备份与恢复步骤](local-database.md)核对迁移、外键、文章及关联。上线前约定可接受的数据丢失量和恢复耗时，安排加密异地副本、定期恢复和告警。若需要时间点恢复，单独设计并验证二进制日志留存。
- [ ] 核对主机、JDK 与依赖支持状态。在隔离环境实测构建、进程托管、磁盘空间、应用和数据库健康监控。生产不对外开放 Actuator，可用受控的公开文章查询作为读链路探测。
- [ ] 回退先停写，再保存异常版本的现场和新增数据。表结构兼容时成对切回旧静态文件及旧 JAR。结构不兼容时恢复到另一个隔离空库，核验配套代码及数据差异，经明确批准后切换。不要清空原库、改历史 SQL 或未经核对覆盖新文章。复测后才恢复写入。

目前上述生产前置条件均需另行落实。此处未在真实 Nginx、HTTPS、生产密钥和生产数据库环境中执行验收。
