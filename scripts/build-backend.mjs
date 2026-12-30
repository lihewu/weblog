import { spawnSync } from 'node:child_process'
import { createHash } from 'node:crypto'
import { existsSync, readFileSync, readdirSync, writeFileSync } from 'node:fs'
import { join } from 'node:path'
import { appPassword, backend, checkSchema, tools, verifyDb } from './database.mjs'

export const jar = join(backend, 'weblog-web/target/weblog-web-0.0.1-SNAPSHOT.jar')
const stamp = jar + '.inputs'

// 只复用当前源码与三个模块 POM 对应的成功构建。时间戳无法识别已删除的文件。
function inputs() {
  const files = ['pom.xml']
  for (const name of ['weblog-module-common', 'weblog-module-admin', 'weblog-web']) {
    files.push(join(name, 'pom.xml'))
    const source = join(backend, name, 'src')
    for (const item of readdirSync(source, { recursive: true, withFileTypes: true })) {
      if (item.isFile()) files.push(join(item.parentPath, item.name).slice(backend.length + 1))
    }
  }
  const hash = createHash('sha256')
  for (const file of files.sort()) {
    hash.update(file + '\0').update(readFileSync(join(backend, file))).update('\0')
  }
  return hash.digest('hex')
}

export function needsBuild() {
  return !existsSync(jar) || !existsSync(stamp) || readFileSync(stamp, 'utf8') !== inputs()
}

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
  const before = inputs()
  const env = { ...localEnvironment(), WEBLOG_TEST_DB_PASSWORD: appPassword('test') }
  const result = spawnSync('cmd.exe', ['/d', '/c', mvn, '-B', '-ntp', '-o',
    '-Dmaven.repo.local=.tools/maven-repository', 'clean', 'package'],
  { cwd: backend, env, windowsHide: true, stdio: 'inherit' })
  if (result.status !== 0) throw new Error('后端离线测试或打包失败，请查看上方输出。')
  if (!existsSync(jar) || before !== inputs()) throw new Error('后端包缺失或构建时源文件已变动，请重新打包。')
  writeFileSync(stamp, before)
}

if (import.meta.main) {
  try {
    buildBackend()
  } catch (error) {
    console.error('[Weblog]', error.message)
    process.exitCode = 1
  }
}
