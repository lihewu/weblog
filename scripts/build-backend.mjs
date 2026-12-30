import { spawnSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { join } from 'node:path'
import { appPassword, backend, checkSchema, tools, verifyDb } from './database.mjs'

export function localEnvironment() {
  // 仅影响子进程。避免个人机器的 Spring 配置将本地命令指向其他资源。
  const env = { ...process.env }
  for (const key of Object.keys(env)) {
    if (/^(SPRING_|WEBLOG_|LOGGING_|SERVER_|MYBATIS|MYSQL_|JAVA_TOOL_OPTIONS|JDK_JAVA_OPTIONS|_JAVA_OPTIONS|MAVEN_|LOGBACK_)/i.test(key)) {
      delete env[key]
    }
  }
  return env
}

export function buildBackend() {
  verifyDb()
  checkSchema('test')
  const mvn = '.tools\\apache-maven-3.9.16\\bin\\mvn.cmd'
  if (!existsSync(join(backend, mvn)) || !existsSync(join(tools, 'maven-repository'))) {
    throw new Error('缺少项目 Maven 或本地仓库。请检查后端 .tools 目录。')
  }
  const env = { ...localEnvironment(), WEBLOG_TEST_DB_PASSWORD: appPassword('test') }
  const result = spawnSync('cmd.exe', ['/d', '/c', mvn, '-B', '-ntp', '-o',
    '-Dmaven.repo.local=.tools/maven-repository', 'clean', 'package'],
  { cwd: backend, env, windowsHide: true, stdio: 'inherit' })
  if (result.status !== 0) throw new Error('后端离线测试或打包失败，请查看上方输出。')
}

if (import.meta.main) {
  try {
    buildBackend()
  } catch (error) {
    console.error('[Weblog]', error.message)
    process.exitCode = 1
  }
}
