import { spawn, spawnSync } from 'node:child_process'
import { once } from 'node:events'
import { existsSync, readFileSync } from 'node:fs'
import { join, resolve } from 'node:path'
import { setTimeout as wait } from 'node:timers/promises'
import { java } from './backend.mjs'
import { localEnvironment } from './build-backend.mjs'
import { backend, tools } from './database.mjs'

const frontend = resolve(backend, '../weblog-vue3')
export const origin = port => 'http://127.0.0.1:' + port

export function checkFrontend(root = frontend) {
  for (const path of ['index.html', 'package.json', 'package-lock.json', 'scripts/start-frontend.mjs', 'node_modules']) {
    if (!existsSync(join(root, path))) throw new Error('缺少 weblog-vue3/' + path + '，请检查本地前端环境。')
  }
  const read = path => JSON.parse(readFileSync(join(root, path), 'utf8'))
  const { dependencies, devDependencies } = read('package.json')
  const lock = read('package-lock.json')
  for (const name of Object.keys({ ...dependencies, ...devDependencies })) {
    const path = 'node_modules/' + name
    if (!existsSync(join(root, path, 'package.json')) ||
        read(path + '/package.json').version !== lock.packages[path]?.version) {
      throw new Error('前端依赖缺少或版本与锁文件不一致，请检查 weblog-vue3/' + path + '。')
    }
  }
}

export function checkRuntime() {
  if (process.platform !== 'win32') throw new Error('联合启停脚本只支持 Windows。')
  checkFrontend()
  const env = { ...localEnvironment(), npm_config_cache: join(tools, 'npm-cache') }
  const options = { encoding: 'utf8', windowsHide: true, timeout: 10000, env, cwd: frontend }
  if (spawnSync('cmd.exe', ['/d', '/c', 'npm.cmd', '--offline', '--version'], options).status !== 0) {
    throw new Error('未找到可用的 npm，请检查 PATH 中的 npm.cmd。')
  }
  const jdk = spawnSync(java, ['-version'], options)
  const compiler = process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin/javac.exe') : 'javac.exe'
  const javac = spawnSync(compiler, ['-version'], options)
  if (jdk.status !== 0 || javac.status !== 0 || !/version "17[."]/.test(jdk.stderr) ||
      !/^javac 17[.\r\n]/.test(javac.stdout)) {
    throw new Error('需要 JDK 17 的 java 和 javac，请检查 JAVA_HOME 或 PATH。')
  }
  if (!existsSync(join(tools, 'apache-maven-3.9.16/bin/mvn.cmd')) || !existsSync(join(tools, 'maven-repository'))) {
    throw new Error('缺少项目 Maven 3.9.16 或离线仓库，请检查后端 .tools。')
  }
}

export async function packageBackend() {
  // 构建在独立子进程中执行，主进程仍可响应重复启动和停止请求。
  const child = spawn(process.execPath, [join(import.meta.dirname, 'build-backend.mjs')],
    { env: localEnvironment(), windowsHide: true, stdio: 'inherit' })
  const [code] = await once(child, 'exit')
  if (code !== 0) throw new Error('离线构建失败，未启动后端。请检查测试结果和本地缓存。')
}

async function get(url) {
  const response = await fetch(url, { redirect: 'error', signal: AbortSignal.timeout(2500) })
  if (!response.ok) throw new Error('HTTP ' + response.status)
  return response
}

export async function waitBackend(alive) {
  for (let i = 0; i < 100 && alive(); i++) {
    try {
      const res = await get(origin(8080) + '/actuator/health')
      if ((await res.json()).status === 'UP' && alive()) return true
    } catch { /* Spring 和连接池初始化期间暂时不可用。 */ }
    await wait(500)
  }
  if (alive()) throw new Error('后端未通过健康检查，请查看上方启动信息和数据库状态。')
  return false
}

export async function verifyFrontend(port) {
  try {
    const home = await get(origin(port) + '/')
    if (!(await home.text()).includes('/src/main.ts')) throw new Error()
    const res = await get(origin(port) + '/api/articles/latest?limit=1')
    const json = await res.json()
    if (json.success !== true || !Array.isArray(json.data)) throw new Error()
  } catch {
    throw new Error('前端页面或文章代理不可用，请检查 ' + port + ' 前端窗口和 8080 后端。')
  }
}
