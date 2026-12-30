-- 由 db/legacy/generate.mjs 从原公开文章生成。只导入缺少来源键的文章。
START TRANSACTION;

SET @new_post = NOT EXISTS (SELECT 1 FROM article WHERE source_key = 'posts.ts/two-layers-of-errors');
SET @topic = (SELECT id FROM category WHERE name = '后端开发');
INSERT INTO category(name) SELECT '后端开发' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article(slug, title, summary, markdown, cover, status, category_id, source_key, created_at, updated_at, published_at)
SELECT 'two-layers-of-errors', 'Spring Boot 接口为什么要保留 HTTP 状态码', '同样是一次失败，空对象和损坏的 JSON 该怎样区分？从一个参数校验接口看统一响应的边界。',
'## 先试两次请求

向 Weblog 的测试接口发送一个空对象，服务端可以把它读成 Java 对象，但必填项都缺失了。再发送一个只有左花括号的请求，这一次解析器连对象都没有读出来。

它们都返回 HTTP 400。要给用户更有用的提示，还得看响应体。前一个是校验失败，业务码为 10001。后一个是请求体无法解析，业务码为 10002。

## 协议与业务各说清一件事

统一的响应结构让页面可以从相同的位置读取错误码和消息。HTTP 状态仍然有自己的用途。例如请求用了错误的方法，框架会给出 405，并可能通过 Allow 响应头告诉客户端这个地址接受哪些方法。

所以处理框架异常时，先保留它给出的状态和响应头，再把正文转换成项目的响应类型。下面这一行是处理器里最值得留下的部分。

```
return new ResponseEntity<>(error, headers, status);
```

## 把边界写进测试

只断言 success 为 false，测试分不出一次参数错误和一次系统异常。补上状态、错误码，再对方法错误检查 Allow，才能发现某次重构是否悄悄丢掉了协议信息。

另一组断言关心响应里不该出现的内容。故意抛出带测试标记的异常，确认公开消息没有包含这个标记，也没有堆栈。日志用 TraceId 串联同一次处理，定位问题时就不必复制请求正文。',
'cabin', 'PUBLISHED', id, 'posts.ts/two-layers-of-errors', '2026-12-29 00:00:00', '2026-12-29 00:00:00', '2026-12-29 00:00:00'
FROM category WHERE @new_post AND name = '后端开发';
SET @topic = (SELECT id FROM tag WHERE name = 'Java');
INSERT INTO tag(name) SELECT 'Java' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 0 FROM article a JOIN tag t ON t.name = 'Java'
WHERE @new_post AND a.source_key = 'posts.ts/two-layers-of-errors';
SET @topic = (SELECT id FROM tag WHERE name = 'Spring Boot');
INSERT INTO tag(name) SELECT 'Spring Boot' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 1 FROM article a JOIN tag t ON t.name = 'Spring Boot'
WHERE @new_post AND a.source_key = 'posts.ts/two-layers-of-errors';
SET @topic = (SELECT id FROM tag WHERE name = '接口设计');
INSERT INTO tag(name) SELECT '接口设计' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 2 FROM article a JOIN tag t ON t.name = '接口设计'
WHERE @new_post AND a.source_key = 'posts.ts/two-layers-of-errors';

SET @new_post = NOT EXISTS (SELECT 1 FROM article WHERE source_key = 'posts.ts/waiting-for-session');
SET @topic = (SELECT id FROM category WHERE name = '前端开发');
INSERT INTO category(name) SELECT '前端开发' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article(slug, title, summary, markdown, cover, status, category_id, source_key, created_at, updated_at, published_at)
SELECT 'waiting-for-session', '刷新页面时，路由守卫在等什么？', '刷新后，内存里的用户信息会消失。用三种状态和一个共享请求，让导航等到确切的答案。',
'## 空值有两种含义

浏览器刚刷新时，Pinia 里的用户信息暂时是空的。这时直接把页面送回登录表单，会让仍有会话的用户绕一圈。如果先展示后台再发请求，又可能短暂露出不该显示的内容。

Weblog 的会话模块区分三种情况。undefined 表示还在等结果，null 表示服务端已经确认未登录，用户对象表示拿到了当前身份。只有最后一种情况可以进入后台。

## 让同时到达的导航共用请求

恢复会话的请求还在路上时，第二次导航可以等待同一个 Promise。请求结束后清空这个临时引用，下次需要时就有机会重新查询。这里抽出一段最短的逻辑，load 负责获取并写入结果。

```
let pending: Promise<void> | undefined

function restore() {
  pending ??= load().finally(() => { pending = undefined })
  return pending
}
```

## 断网也要留一条重试的路

收到 401，可以明确地展示登录页。如果是超时或服务暂时不可用，仍然不能打开后台，但也不应永久缓存一个未登录结论。保留待确认状态，下一次导航就能重试。

这里讨论的是前端如何等待结果。最终能否读取数据，要由服务端逐次判断。对于这篇公开文章，打开页面根本不需要发出管理员会话请求。',
'train', 'PUBLISHED', id, 'posts.ts/waiting-for-session', '2026-12-29 00:00:00', '2026-12-29 00:00:00', '2026-12-29 00:00:00'
FROM category WHERE @new_post AND name = '前端开发';
SET @topic = (SELECT id FROM tag WHERE name = 'Vue 3');
INSERT INTO tag(name) SELECT 'Vue 3' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 0 FROM article a JOIN tag t ON t.name = 'Vue 3'
WHERE @new_post AND a.source_key = 'posts.ts/waiting-for-session';
SET @topic = (SELECT id FROM tag WHERE name = 'Pinia');
INSERT INTO tag(name) SELECT 'Pinia' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 1 FROM article a JOIN tag t ON t.name = 'Pinia'
WHERE @new_post AND a.source_key = 'posts.ts/waiting-for-session';
SET @topic = (SELECT id FROM tag WHERE name = 'Vue Router');
INSERT INTO tag(name) SELECT 'Vue Router' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 2 FROM article a JOIN tag t ON t.name = 'Vue Router'
WHERE @new_post AND a.source_key = 'posts.ts/waiting-for-session';

SET @new_post = NOT EXISTS (SELECT 1 FROM article WHERE source_key = 'posts.ts/a-sky-for-every-theme');
SET @topic = (SELECT id FROM category WHERE name = '前端开发');
INSERT INTO category(name) SELECT '前端开发' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article(slug, title, summary, markdown, cover, status, category_id, source_key, created_at, updated_at, published_at)
SELECT 'a-sky-for-every-theme', '用 Vue 3 给博客换一片天空', '从海边的白昼到月光下的车站，用 CSS 变量和一点 Vue 响应式状态，让壁纸、卡片和阅读背景各得其所。',
'## 从一张海边壁纸开始

试着在首页点一下月亮。海岸线还在，太阳落下去了，铁道旁的信号灯亮了起来。再点一次太阳，白天选过的那张图也会回来。

如果只用一个变量保存当前壁纸，切到深夜就得覆盖白天的选择。这里把壁纸按主题分别记住，再单独记下最近用过的亮色主题。这样从秋实切到深夜再回来，仍然能看见秋天的车站。

## 让卡片透光，让文字保持清晰

给整张卡片设置 opacity 有个小问题。背景变淡时，标题、图片和按钮也一起变淡。把透明度交给背景色就简单多了，卡片里的文字始终保持原来的颜色。

下面是一个最小例子。滑块改变父元素上的变量，下面每张卡片都能读到这个值。就算浏览器没有模糊效果，半透明的白色底也能把内容和背景分开。

```
.card {
  background: rgb(255 255 255 / var(--card-opacity, 0.9));
  backdrop-filter: blur(18px);
}
```

## 进入正文，把风景让给文字

同一片高光落在海面上很漂亮，落在两行代码之间却会引人分心。进入文章时，页面给壁纸加上更强的虚化和一层底色，正文沿用稳定的行宽与行距。

夜里读长文，还可以在外观设置里选纯色。这个选择只影响阅读页，返回首页依然能看到完整的风景。想检验这两个场景是否独立，可以切成纯色后返回首页，再打开另一篇文章。',
'desk', 'PUBLISHED', id, 'posts.ts/a-sky-for-every-theme', '2026-12-30 00:00:00', '2026-12-30 00:00:00', '2026-12-30 00:00:00'
FROM category WHERE @new_post AND name = '前端开发';
SET @topic = (SELECT id FROM tag WHERE name = 'Vue 3');
INSERT INTO tag(name) SELECT 'Vue 3' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 0 FROM article a JOIN tag t ON t.name = 'Vue 3'
WHERE @new_post AND a.source_key = 'posts.ts/a-sky-for-every-theme';
SET @topic = (SELECT id FROM tag WHERE name = 'CSS');
INSERT INTO tag(name) SELECT 'CSS' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 1 FROM article a JOIN tag t ON t.name = 'CSS'
WHERE @new_post AND a.source_key = 'posts.ts/a-sky-for-every-theme';
SET @topic = (SELECT id FROM tag WHERE name = '主题设计');
INSERT INTO tag(name) SELECT '主题设计' FROM DUAL WHERE @new_post AND @topic IS NULL;
INSERT INTO article_tag(article_id, tag_id, sort_order)
SELECT a.id, t.id, 2 FROM article a JOIN tag t ON t.name = '主题设计'
WHERE @new_post AND a.source_key = 'posts.ts/a-sky-for-every-theme';

COMMIT;
