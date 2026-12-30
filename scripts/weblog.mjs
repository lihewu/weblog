import { hash } from 'node:crypto'
import { once } from 'node:events'
import { readFileSync, realpathSync } from 'node:fs'
import { connect, createServer } from 'node:net'
import { join } from 'node:path'
import { startBackend } from './backend.mjs'
import { needsBuild } from './build-backend.mjs'
import { checkSchema, listening, local, startDb, stopDb } from './database.mjs'
import { checkRuntime, origin, packageBackend, verifyFrontend, waitBackend } from './local-runtime.mjs'

const show = message => console.log('[Weblog] ' + message)
const addresses = port => `前台 ${origin(port)}/\n[Weblog] 后台 ${origin(port)}/admin/login`

function projectPipe() {
  try {
    const key = realpathSync.native(local).toLowerCase() + readFileSync(join(local, 'instance.id'), 'utf8')
    return `\\\\.\\pipe\\weblog-local-${hash('sha256', key)}`
  } catch {
    throw new Error('找不到项目数据库实例记录。请按 docs/local-database.md 检查原目录，切勿重复初始化。')
  }
}

async function contact(pipe, command) {
  const socket = connect(pipe)
  socket.setTimeout(command === 'stop' ? 180000 : 10000, () => socket.destroy(new Error('原服务窗口未响应，请检查该窗口。')))
  try {
    await once(socket, 'connect')
    socket.write(command)
    let reply = ''
    for await (const chunk of socket) reply += chunk
    if (!reply) throw new Error('未收到服务状态，请检查原窗口。')
    const { message, failed } = JSON.parse(reply)
    show(message)
    if (failed) process.exitCode = 1
  } catch (error) {
    if (command === 'stop' && error.code === 'ENOENT') {
      show('本项目没有正在运行的联合启动窗口，未停止任何进程。')
      return
    }
    throw new Error('无法联系原启动窗口，请查看该窗口的运行状态。')
  } finally {
    socket.destroy()
  }
}

async function closeBackend(child, ended) {
  if (!child || child.exitCode !== null || child.signalCode) return
  child.stdin.end()
  let timer
  try {
    await Promise.race([ended, new Promise((_, reject) => {
      timer = setTimeout(() => reject(new Error('后端尚未完成停机，保留数据库。请检查原窗口。')), 45000)
    })])
  } finally {
    clearTimeout(timer)
  }
}

async function run(pipe) {
  let databasePid, child, ended, frontend
  let ready = false
  let stopping = false
  const stop = Promise.withResolvers()
  const finished = Promise.withResolvers()
  function requestStop() {
    stopping = true
    stop.resolve()
  }

  // 所有关闭动作都在原窗口内完成。第二个窗口不能提供 PID、端口、命令或路径。
  async function handle(command) {
    if (command === 'stop') {
      requestStop()
      return finished.promise
    }
    if (command !== 'open') throw new Error('不支持的启动请求。')
    if (stopping) return { message: '正在停止，请等待原窗口退出后再启动。' }
    if (!ready) return { message: '本项目正在启动，请等待原窗口打开浏览器。' }
    await verifyFrontend(frontend.port)
    await frontend.open()
    return { message: '服务已运行，已请求打开浏览器。\n[Weblog] ' + addresses(frontend.port) }
  }
  const server = createServer(socket => {
    socket.on('error', () => socket.destroy())
    socket.setTimeout(5000, () => socket.destroy())
    socket.once('data', async command => {
      socket.setTimeout(0)
      try {
        socket.end(JSON.stringify(await handle(command.toString())))
      } catch (error) {
        socket.end(JSON.stringify({ failed: true, message: error.message }))
      }
    })
  })
  try {
    await once(server.listen(pipe), 'listening')
  } catch (error) {
    if (error.code === 'EADDRINUSE') return contact(pipe, 'open')
    throw new Error('无法建立本项目的启动管道，请检查本地运行权限。')
  }
  process.on('SIGINT', requestStop)
  process.on('SIGTERM', requestStop)
  process.on('SIGHUP', requestStop)
  try {
    show('检查本地环境。请保留窗口，按 Ctrl+C 或运行 stop-weblog.cmd 停止。')
    checkRuntime()
    if (await listening(8080)) throw new Error('8080 已被其他后端或程序占用。请检查原窗口，未结束占用进程。')
    if (stopping) return
    show('正在核对本项目的 MySQL 8.4 和数据库版本…')
    databasePid = await startDb()
    show((databasePid ? '已启动' : '沿用已有') + ' MySQL 127.0.0.1:3307')
    checkSchema('dev')
    if (stopping) return
    if (needsBuild()) {
      show('后端未打包或源码已变动，正在使用本地缓存离线测试打包，请稍候…')
      await packageBackend()
      if (stopping) return
    }

    show('正在启动 Spring Boot…')
    child = await startBackend({ managed: true })
    child.stdin.on('error', () => { /* 进程已退出时由 close 事件统一处理。 */ })
    child.once('error', () => { process.exitCode = 1 })
    ended = new Promise(resolve => child.once('close', () => {
      if (!stopping) {
        console.error('[Weblog] 后端意外退出，请检查 JDK、端口、数据源和上方错误。')
        process.exitCode = 1
        requestStop()
      }
      resolve()
    }))
    const healthy = await waitBackend(() => !stopping && child.exitCode === null && !child.signalCode)
    if (stopping) return
    if (!healthy) throw new Error('后端启动过程中退出，请检查上方启动信息。')
    const { startFrontend } = await import('../weblog-vue3/scripts/start-frontend.mjs')
    frontend = await startFrontend({ managed: true })
    await verifyFrontend(frontend.port)
    if (stopping) return
    ready = true
    show(addresses(frontend.port))
    show('服务已就绪。请保留此窗口，按 Ctrl+C 或双击 stop-weblog.cmd 停止。')
    if (frontend.close) await frontend.open()
    else show('沿用单独启动的前端，联合停止时会保留它。')
    await stop.promise
  } finally {
    requestStop()
    let failed = false
    if (frontend?.close) {
      try { await frontend.close() }
      catch { failed = true; console.error('[Weblog] 请核对本窗口的前端关闭状态。') }
    }
    try {
      await closeBackend(child, ended)
      if (databasePid) {
        if (await listening(8080)) throw new Error('8080 仍在使用，保留项目数据库。')
        await stopDb(databasePid)
        show('本次启动的 MySQL 已正常关闭。')
      }
    } catch (error) {
      failed = true
      console.error('[Weblog]', error.message)
    }
    const message = failed ? '未完全停止，请查看原窗口，未强制结束进程。'
      : '联合启动已结束。独立启动的服务保持原状。'
    if (failed) process.exitCode = 1
    if (ready || failed) show(message)
    server.close()
    finished.resolve({ message, failed })
  }
}

try {
  const pipe = projectPipe()
  if (process.argv[2] === 'stop') await contact(pipe, 'stop')
  else if (process.argv[2] === 'start') await run(pipe)
  else throw new Error('请使用 start-weblog.cmd 或 stop-weblog.cmd。')
} catch (error) {
  console.error('[Weblog] 操作失败。', error.message)
  process.exitCode = 1
}
