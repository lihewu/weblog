import assert from 'node:assert/strict'
import { once } from 'node:events'
import { createServer } from 'node:http'
import { join } from 'node:path'
import { test } from 'node:test'
import { checkFrontend, verifyFrontend, waitBackend } from '../local-runtime.mjs'

test('前端入口缺失时直接提示具体相对路径', () => {
  assert.throws(() => checkFrontend(join(import.meta.dirname, 'absent')), /weblog-vue3\/index.html/)
})

test('后端已经退出时立即结束等待', async () => {
  assert.equal(await waitBackend(() => false), false)
})

// 仅检查启动脚本识别错误响应的逻辑。真实服务另在 Windows 联调。
for (const [name, home, latest] of [
  ['非 Weblog 页面', 'other', '{"success":true,"data":[]}'],
  ['代理返回 SPA 入口', '/src/main.ts', '<html>'],
  ['文章查询业务失败', '/src/main.ts', '{"success":false,"data":[]}'],
  ['文章结果结构不正确', '/src/main.ts', '{"success":true,"data":null}'],
]) {
  test('拒绝误报就绪 · ' + name, async t => {
    const server = createServer((req, res) => res.end(req.url === '/' ? home : latest))
    await once(server.listen(0, '127.0.0.1'), 'listening')
    t.after(() => server.close())
    await assert.rejects(verifyFrontend(server.address().port), /文章代理不可用/)
  })
}
