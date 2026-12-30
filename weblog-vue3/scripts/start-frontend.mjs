import { hash } from 'node:crypto'
import { once } from 'node:events'
import { realpathSync } from 'node:fs'
import { connect, createServer as createPipeServer } from 'node:net'
import { createServer } from 'vite'

const host = '127.0.0.1'
const preferredPort = 5182
const project = realpathSync.native(process.cwd()).toLowerCase()
const pipe = `\\\\.\\pipe\\weblog-frontend-${hash('sha256', project)}`

async function reopen() {
  const client = connect(pipe)
  client.setTimeout(3000, () => client.destroy(new Error('原启动窗口未响应，请检查该窗口。')))
  let reply = ''
  for await (const chunk of client) reply += chunk
  const port = Number(reply)
  if (port) console.log(`[Weblog] 已在运行，重新打开 http://${host}:${port}/`)
  else console.log('[Weblog] 正在启动，请等待原窗口打开浏览器。')
}

async function start() {
  if (process.platform !== 'win32') throw new Error('此启动方式用于 Windows，其他系统请使用 npm run dev。')

  // 先独占当前项目的命名管道，再让 Vite 选端口。进程退出后由 Windows 释放管道。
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
    if (error.code === 'EADDRINUSE') return reopen()
    throw error
  }
  instance.unref()

  vite = await createServer({
    clearScreen: false,
    server: { host, port: preferredPort, strictPort: false, open: true },
  })
  await vite.listen()
  const port = vite.httpServer.address().port
  process.title = `Weblog - ${host}:${port} - Ctrl+C`
  if (port !== preferredPort) console.log(`[Weblog] ${preferredPort} 不可用，已切换至 ${port}。`)
  console.log(`[Weblog] 前端已启动 http://${host}:${port}/  请保留此窗口，按 Ctrl+C 停止服务。`)
  vite.bindCLIShortcuts({ print: true })
}

start().catch(error => {
  console.error('[Weblog] 启动失败', error.message)
  process.exit(1)
})
