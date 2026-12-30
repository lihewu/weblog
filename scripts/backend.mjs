import { spawn } from 'node:child_process'
import { existsSync } from 'node:fs'
import { join } from 'node:path'
import { appPassword, backend, checkSchema, listening, verifyDb } from './database.mjs'
import { localEnvironment, jar } from './build-backend.mjs'

export { jar }
export const java = process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin/java.exe') : 'java.exe'

export async function startBackend({ managed = false } = {}) {
  verifyDb()
  checkSchema('dev')
  if (!existsSync(jar)) throw new Error('缺少后端包。请先执行 node scripts/build-backend.mjs。')
  if (await listening(8080)) throw new Error('8080 已占用，请检查原服务。')
  const mode = managed ? ['local-managed'] : []
  return spawn(java, ['-jar', jar, ...mode, '--spring.profiles.active=dev', '--server.address=127.0.0.1', '--server.port=8080'],
    { cwd: backend, windowsHide: true, stdio: managed ? ['pipe', 'inherit', 'inherit'] : 'inherit',
      env: { ...localEnvironment(), WEBLOG_DEV_DB_PASSWORD: appPassword('dev') } })
}

if (import.meta.main) {
  try {
    const child = await startBackend()
    child.on('error', () => { console.error('[Weblog] 无法启动 Java，请检查 JDK 17。'); process.exitCode = 1 })
    child.on('exit', code => { process.exitCode = code ?? 1 })
  } catch (error) {
    console.error('[Weblog]', error.message)
    process.exitCode = 1
  }
}
