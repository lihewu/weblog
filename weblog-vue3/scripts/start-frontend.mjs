import { hash } from 'node:crypto'
import { once } from 'node:events'
import { realpathSync } from 'node:fs'
import { connect, createServer as createPipeServer } from 'node:net'
import { resolve } from 'node:path'
import { createServer } from 'vite'

const host = '127.0.0.1'
const preferredPort = 5182

async function reopen(pipe) {
  const client = connect(pipe)
  client.setTimeout(3000, () => client.destroy(new Error('原启动窗口未响应，请检查该窗口。')))
  let reply = ''
  for await (const chunk of client) reply += chunk
  const port = Number(reply)
  if (!Number.isInteger(port) || port < 0 || port > 65535) throw new Error('原启动窗口未返回有效端口。')
  if (port) console.log(`[Weblog] 已在运行，重新打开 http://${host}:${port}/`)
  else console.log('[Weblog] 正在启动，请等待原窗口打开浏览器。')
  return port
}

export async function startFrontend({ managed = false, root = resolve(import.meta.dirname, '..') } = {}) {
  if (process.platform !== 'win32') throw new Error('此启动方式用于 Windows，其他系统请使用 npm run dev。')
  const project = realpathSync.native(root).toLowerCase()
  const pipe = `\\\\.\\pipe\\weblog-frontend-${hash('sha256', project)}`

  // 与单独启动的旧实例使用同一管道。借用方只能请求打开浏览器，没有关闭方法。
  let vite
  const instance = createPipeServer(socket => {
    socket.on('error', () => socket.destroy())
    const port = vite?.httpServer?.address()?.port
    socket.end(String(port ?? 0))
    if (port) vite.openBrowser()
  })
  try {
    await once(instance.listen(pipe), 'listening')
  } catch (error) {
    if (error.code !== 'EADDRINUSE') throw error
    const port = await reopen(pipe)
    if (managed && !port) throw new Error('单独启动的前端尚未就绪，请稍后再次启动。')
    return { port, open: () => reopen(pipe) }
  }
  instance.unref()

  async function close() {
    instance.close()
    await vite?.close()
  }
  try {
    vite = await createServer({
      root, clearScreen: false,
      server: { host, port: preferredPort, strictPort: false, open: !managed },
    })
    await vite.listen()
    const port = vite.httpServer.address().port
    if (port !== preferredPort) console.log(`[Weblog] ${preferredPort} 不可用，已切换至 ${port}。`)
    if (!managed) {
      process.title = `Weblog - ${host}:${port} - Ctrl+C`
      console.log(`[Weblog] 前端已启动 http://${host}:${port}/  请保留此窗口，按 Ctrl+C 停止服务。`)
      vite.bindCLIShortcuts({ print: true })
    }
    return { port, close, open: () => vite.openBrowser() }
  } catch (error) {
    await close()
    throw error
  }
}

if (import.meta.main) startFrontend().catch(error => {
  console.error('[Weblog] 启动失败', error.message)
  process.exit(1)
})
