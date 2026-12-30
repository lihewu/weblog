# 文章接口与发布规则

开发时浏览器使用同源前缀 `/api`，Vite 代理移除前缀再转发至后端。下表使用后端路径。统一返回 `Response<T>`，调用方同时检查 HTTP 状态和业务结果。后台需登录，每次写操作前按[认证约定](admin.md)获取新 CSRF 令牌。

## 管理后台

| 方法和路径 | 请求与结果 |
|---|---|
| `GET /admin/articles` | `page`、`size`、标题 `q` 和可选 `status=DRAFT` 或 `PUBLISHED`。按修改时间、ID 倒序，列表不含正文 |
| `GET /admin/articles/{id}` | 返回完整编辑数据。ID 使用十进制字符串传给浏览器 |
| `POST /admin/articles` | 新建草稿。作者取当前会话，不接收版本号 |
| `POST /admin/articles/{id}` | 提交完整表单和当前 `version`，原来已发布的文章会直接更新，保留发布时间 |
| `POST /admin/articles/{id}/publish` | 提交当前 `version`。从草稿发布，记录发布时间 |
| `POST /admin/articles/{id}/withdraw` | 提交当前 `version`。转为草稿并清空发布时间，保留正文和地址 |

- 表单含 `title`（1～160）、唯一 `slug`（1～120，小写字母和数字，词间可用单个短横线）、`summary`（最多 400）、`markdown`（必传，最多 200000，草稿允许空正文）和 `cover`（desk、train 或 cabin）。长度按 UTF-16 计。显示时应将标题、摘要当纯文本，Markdown 解析后须过滤 HTML。
- 文章首次保存版本为 1，此后修改、发布、下架均检查版本并加 1。旧版本冲突后请保留本地输入，先打开新页面比对，禁止自动覆盖。修改 slug 会更换原公开地址。没有永久删除接口。
- 400/10001 表示字段或分页错误，400/12005 表示无法发布空白正文，404/12001 表示文章不存在，409/12002 表示地址重复，409/12003 表示版本冲突，409/12004 表示状态不允许操作。

## 分类与标签

后台页面为 `/admin/topics`。接口沿用管理员认证、CSRF 和统一响应。以下路径的 `{kind}` 为 `CATEGORY` 或 `TAG`。

| 方法和路径 | 请求与结果 |
|---|---|
| `GET /admin/topics` | 返回 `categories` 与 `tags`。每项含字符串 `id`、`name`、`version`、`enabled` 和包含草稿的关联篇数 `count` |
| `POST /admin/topics/{kind}` | 传 `name` 新建。名称规范化后去两端空白，最长 40 个 UTF-16 单元，各类型内唯一。已停用名称继续保留 |
| `POST /admin/topics/{kind}/{id}` | 传 `name`、`enabled` 和当前 `version` 改名、停用或恢复。两种写接口成功时 `data` 均为 null，随后重新查询列表 |

文章编辑详情带有 `topics`。提交时可传 `"topics":{"categoryId":"1","tagIds":["3","5"]}`，最多 1 个分类和 10 个不重复的有序标签。传 `"topics":{"categoryId":null,"tagIds":[]}` 解除全部关联。旧客户端省略整个字段时保留既有关联。关联和文章在同一事务内更新。

改名会同步改变关联文章的展示名称，旧的名称筛选链接不再匹配。有关联的项目禁止停用，含草稿。404/13001 表示项目不存在，409/13002 表示重名，409/13003 表示仍在使用，409/13004 表示版本冲突，400/13005 表示所选项目已不可用。

## 公开阅读

| GET 路径 | 结果 |
|---|---|
| `/articles/latest?limit=3` | 默认 5 篇，1～20 篇，按发布时间和 ID 倒序 |
| `/articles?page=1&size=12&q=关键词` | 已发布文章卡片。可检索标题、摘要、正文、分类和标签。可按分类 `category`、标签 `tag` 组合筛选。关键词以空白拆分，忽略英文大小写，多个条件取交集，最多 160 个字符和 10 个词。百分号和下划线按字面匹配 |
| `/articles/by-slug/{slug}` | `article` 卡片、`markdown` 正文及 `newer`、`older` 相邻链接 |
| `/articles/topics` | 仅返回已发布文章关联的分类标签与相应数量 |
| `/articles/archives?page=1&size=50` | 归档标题、地址与发布时间 |

分页结果为 `items`、`total`、`page`、`size`，页码从 1 开始，每页 1～100 项。公开列表不传正文。未发布、下架及不存在的文章统一返回 404。相邻链接、归档、列表、搜索和计数均限制为已发布状态。全文检索适合本地个人博客规模，目前没有独立搜索服务。
