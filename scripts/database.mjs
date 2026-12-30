// 项目本地 MySQL。只接受固定回环端口、本目录下的 CA、数据目录和已登记实例。
import { spawn, spawnSync } from 'node:child_process'
import { createHash, randomBytes } from 'node:crypto'
import { existsSync, lstatSync, mkdirSync, readFileSync, readdirSync, realpathSync, renameSync, unlinkSync, writeFileSync } from 'node:fs'
import { createConnection } from 'node:net'
import { join, resolve } from 'node:path'
import { setTimeout as wait } from 'node:timers/promises'

export const backend = resolve(import.meta.dirname, '../weblog-springboot')
export const tools = join(backend, '.tools')
export const local = join(tools, 'local')
const base = join(tools, 'mysql-8.4')
const data = join(tools, 'mysql-data')
const migrationDir = join(backend, 'db/migration')
const bin = name => join(base, 'bin', name + '.exe')
const privateFile = name => join(local, name + '.cnf')
const instanceId = join(local, 'instance.id')
const port = 3307
const host = '127.0.0.1'
const options = { windowsHide: true, encoding: 'utf8', timeout: 30000 }
const envs = ['dev', 'test']

function checkPaths() {
  if (process.platform !== 'win32' || !existsSync(bin('mysqld')) || !existsSync(bin('mysql'))) {
    throw new Error('需要 Windows 和项目 .tools/mysql-8.4 下已解压的 MySQL 8.4。')
  }
  for (const path of [tools, base, local, data]) {
    if (existsSync(path) && (lstatSync(path).isSymbolicLink() || !lstatSync(path).isDirectory())) {
      throw new Error('本地数据库路径异常，已停止操作。')
    }
  }
}

function createPrivateDirectory(path) {
  mkdirSync(path)
  const user = spawnSync('whoami.exe', ['/user', '/fo', 'csv', '/nh'], options)
  const sid = user.stdout?.match(/S-1-\d+(?:-\d+)+/)?.[0]
  // 先收紧新目录，再写入凭据或数据库文件。不改变其他目录权限。
  if (!sid || spawnSync('icacls.exe', [path, '/inheritance:r', '/grant:r',
    `*${sid}:(OI)(CI)F`, '*S-1-5-18:(OI)(CI)F'], options).status !== 0) {
    throw new Error('当前用户专用目录创建失败，未写入凭据。')
  }
}

function clientFile(name, user, password) {
  const escaped = password.replaceAll('\\', '\\\\').replaceAll('"', '\\"')
  writeFileSync(privateFile(name), `[client]\nuser=${user}\npassword="${escaped}"\n`, { flag: 'wx' })
}

export function appPassword(profile) {
  if (!envs.includes(profile)) throw new Error('未知的本地环境。')
  const value = readFileSync(privateFile(profile), 'utf8').match(/^password="([a-f0-9]{64})"$/m)?.[1]
  if (!value) throw new Error('缺少有效的本地数据库配置。')
  return value
}

function clientOptions(account) {
  return [`--defaults-file=${privateFile(account)}`, '--no-login-paths', '--protocol=TCP',
    `--host=${host}`, `--port=${port}`, '--ssl-mode=VERIFY_CA',
    `--ssl-ca=${join(data, 'ca.pem')}`, '--default-character-set=utf8mb4']
}

function mysql(input, account = 'root', schema) {
  const args = [...clientOptions(account), '--connect-timeout=3', '--batch', '--skip-column-names', '--raw']
  if (Buffer.isBuffer(input)) args.push('--binary-mode', '--local-infile=0')
  if (schema) args.push(`--database=weblog_${schema}`)
  if (account === 'initial') args.push('--connect-expired-password')
  const result = spawnSync(bin('mysql'), args, { ...options, input, timeout: Buffer.isBuffer(input) ? 300000 : options.timeout, maxBuffer: 16 * 1024 * 1024 })
  if (result.status !== 0) {
    // 客户端的原始诊断可能包含操作值，仅携带错误号和行号。
    const code = result.stderr?.match(/ERROR \d+(?: \(\w+\))?(?: at line \d+)?/)?.[0]
    throw new Error('项目 MySQL 请求失败。' + (code ?? result.error?.code ?? '请检查本地实例状态。'))
  }
  return result.stdout.trim()
}

export function listening(number = port) {
  return new Promise(resolve => {
    const connection = createConnection({ host, port: number })
    const finish = result => { connection.destroy(); resolve(result) }
    connection.setTimeout(800, () => finish(false))
    connection.once('error', () => finish(false)).once('connect', () => finish(true))
  })
}

function identity() {
  const [version, id, dbPort, dir, bind, mysqlx] = mysql(
    'SELECT VERSION(),@@server_uuid,@@port,@@datadir,@@bind_address,COUNT(*) FROM information_schema.plugins WHERE plugin_name="mysqlx" AND plugin_status="ACTIVE";'
  ).split('\t')
  if (!version.startsWith('8.4.') || !id || Number(dbPort) !== port || bind !== host || mysqlx !== '0'
      || realpathSync.native(dir) !== realpathSync.native(data)) {
    throw new Error('3307 上的数据库与项目实例不一致，已停止操作。')
  }
  return id
}

export function verifyDb() {
  checkPaths()
  if (!existsSync(instanceId) || readFileSync(instanceId, 'utf8').trim() !== identity()) {
    throw new Error('缺少本地实例记录或标识不匹配，请先检查 .tools/local 与 mysql-data。')
  }
}

async function launch() {
  const args = ['--no-defaults', '--no-monitor', `--basedir=${base}`, `--datadir=${data}`, `--port=${port}`,
    `--bind-address=${host}`, '--mysqlx=OFF', '--local-infile=OFF', '--secure-file-priv=NULL',
    '--require-secure-transport=ON', '--skip-log-bin', '--default-time-zone=+08:00',
    '--character-set-server=utf8mb4', '--collation-server=utf8mb4_0900_ai_ci',
    `--log-error=${join(local, 'mysql.err')}`, `--pid-file=${join(local, 'mysql.pid')}`]
  const child = spawn(bin('mysqld'), args, { cwd: base, windowsHide: true, stdio: 'ignore', detached: true })
  let failed = false
  child.on('error', () => { failed = true })
  child.unref()
  for (let i = 0; i < 180 && child.exitCode == null && !failed; i++) {
    await wait(350)
    if (await listening() && existsSync(join(local, 'mysql.pid')) &&
        Number(readFileSync(join(local, 'mysql.pid'), 'utf8')) === child.pid) return child.pid
  }
  throw new Error('MySQL 未能就绪，请检查 .tools/local/mysql.err 和 3307 端口。')
}

export async function startDb() {
  checkPaths()
  if (!existsSync(instanceId)) throw new Error('请先按说明初始化本地数据库。')
  const pid = await listening() ? null : await launch()
  verifyDb()
  return pid
}

export async function stopDb(expectedPid) {
  verifyDb()
  if (expectedPid && Number(readFileSync(join(local, 'mysql.pid'), 'utf8')) !== expectedPid) {
    throw new Error('实例进程已变化，未停止。')
  }
  mysql('SHUTDOWN;')
  for (let i = 0; i < 120; i++) {
    if (!existsSync(join(local, 'mysql.pid')) && !await listening()) return
    await wait(250)
  }
  throw new Error('数据库仍在关闭中，请稍后检查。')
}

async function initialize() {
  checkPaths()
  if (existsSync(local) || existsSync(data) || await listening()) {
    throw new Error('数据目录、私有配置目录已存在或 3307 已占用。初始化只允许执行一次。')
  }
  createPrivateDirectory(local)
  createPrivateDirectory(data)
  // --console 将一次性口令留在进程内存中，不输出初始化内容或写入日志。
  const result = spawnSync(bin('mysqld'), ['--no-defaults', '--initialize', '--console',
    `--basedir=${base}`, `--datadir=${data}`], { ...options, cwd: base, timeout: 180000 })
  const initial = result.stderr?.match(/temporary password is generated for root@localhost: (.+)/)?.[1]
  if (result.status !== 0 || !initial) throw new Error('数据库初始化未完成，请保留目录并检查权限和磁盘空间。')
  clientFile('initial', 'root', initial)
  const password = randomBytes(32).toString('hex')
  clientFile('root', 'root', password)
  await launch()
  provision(password)
}

function provision(password) {
  mysql(`ALTER USER USER() IDENTIFIED BY '${password}';`, 'initial')
  unlinkSync(privateFile('initial'))
  const uuid = identity()
  for (const profile of envs) {
    const name = `weblog_${profile}`
    const secret = randomBytes(32).toString('hex')
    clientFile(profile, name, secret)
    mysql(`CREATE DATABASE ${name} CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
           CREATE USER '${name}'@'127.0.0.1' IDENTIFIED BY '${secret}' REQUIRE SSL;`)
  }
  writeFileSync(instanceId, uuid, { flag: 'wx' })
}

function migrations() {
  return readdirSync(migrationDir).filter(file => /^V\d{3}__[a-z0-9_]+\.sql$/.test(file)).sort().map(file => {
    const sql = readFileSync(join(migrationDir, file), 'utf8').replaceAll('\r\n', '\n')
    return { file, sql, checksum: createHash('sha256').update(sql).digest('hex') }
  })
}

function pending(profile, scripts) {
  const rows = mysql('SELECT script,checksum FROM schema_migration ORDER BY script;', 'root', profile)
  const applied = rows ? rows.split(/\r?\n/) : []
  applied.forEach((row, index) => {
    const script = scripts[index]
    if (!script || row !== script.file + '\t' + script.checksum) {
      throw new Error('数据库迁移历史与当前代码不符。请先核对版本和备份。')
    }
  })
  return scripts.slice(applied.length)
}

function migrate(testOnly = false) {
  verifyDb()
  const scripts = migrations()
  if (!scripts.length) throw new Error('未找到版本化 SQL。')
  for (const profile of testOnly ? ['test'] : ['test', 'dev']) {
    mysql(`CREATE TABLE IF NOT EXISTS schema_migration (
      script VARCHAR(120) PRIMARY KEY, checksum CHAR(64) NOT NULL,
      applied_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
    ) ENGINE=InnoDB;`, 'root', profile)
    for (const { file, sql, checksum } of pending(profile, scripts)) {
      // MySQL DDL 会隐式提交。仅在全部语句成功后登记，部分失败不会自动清库。
      mysql(`${sql}\nINSERT INTO schema_migration(script,checksum) VALUES ('${file}','${checksum}');`,
        'root', profile)
      console.log(`[Weblog] weblog_${profile} 已应用 ${file}`)
    }
    const name = 'weblog_' + profile
    for (const table of ['admin_user', 'article', 'category', 'tag', 'article_tag']) {
      mysql(`GRANT SELECT, INSERT, UPDATE ON ${name}.${table} TO '${name}'@'127.0.0.1';`)
    }
  }
}

export function checkSchema(profile) {
  if (!envs.includes(profile)) throw new Error('未知的本地环境。')
  const scripts = migrations()
  if (!scripts.length || pending(profile, scripts).length) throw new Error('数据库版本落后，请先备份再运行 migrate。')
  const result = mysql('SELECT DATABASE(),CURRENT_USER(),@@character_set_connection;', profile, profile)
  if (result !== `weblog_${profile}\tweblog_${profile}@127.0.0.1\tutf8mb4`) throw new Error('应用账号或库不匹配。')
}

function verifySeparation() {
  verifyDb()
  for (const profile of envs) {
    checkSchema(profile)
    const other = envs.find(value => value !== profile)
    try {
      mysql(`SELECT id FROM weblog_${other}.article LIMIT 0;`, profile, profile)
    } catch (error) {
      if (/ERROR (1142|1044)\b/.test(error.message)) continue
      throw error
    }
    throw new Error('跨库权限检查未通过。')
  }
  console.log('[Weblog] 开发和测试库已就绪，账号相互隔离。')
}

// 备份只包含开发库的结构和数据，不含实例账号和授权。仅完整输出才可见为 .sql。
export function backupDev() {
  verifyDb()
  const dir = join(local, 'backups')
  if (!existsSync(dir)) mkdirSync(dir)
  if (lstatSync(dir).isSymbolicLink()) throw new Error('备份目录异常。')
  const stamp = new Date().toISOString().replace(/[:.]/g, '-')
  const file = join(dir, 'weblog_dev-' + stamp + '.sql')
  const pendingFile = file + '.part'
  const result = spawnSync(bin('mysqldump'), [...clientOptions('root'), '--single-transaction',
    '--skip-add-drop-table', '--skip-add-locks', '--no-tablespaces', '--set-gtid-purged=OFF',
    '--skip-lock-tables', '--hex-blob', '--result-file=' + pendingFile, 'weblog_dev'],
  { ...options, timeout: 300000 })
  if (result.status !== 0) throw new Error('开发库备份失败，请检查本地磁盘与实例。')
  const contents = readFileSync(pendingFile)
  if (!contents.subarray(-160).toString().includes('Dump completed on')) throw new Error('备份不完整。')
  const checksum = createHash('sha256').update(contents).digest('hex')
  writeFileSync(file + '.sha256', checksum + '\n', { flag: 'wx' })
  renameSync(pendingFile, file)
  console.log('[Weblog] 已生成开发库备份及校验文件', file)
  return file
}

// 只接受本次在受保护目录中直接导出的开发快照，不接受路径、库名或外部 SQL。
function rehearse() {
  verifyDb()
  checkSchema('dev')
  const tables = ['admin_user', 'article', 'article_tag', 'category', 'schema_migration', 'tag']
  if (mysql('SHOW FULL TABLES;', 'root', 'dev').split(/\r?\n/).sort().join('\n') !==
      tables.map(table => table + '\tBASE TABLE').join('\n') || mysql('SHOW TRIGGERS;', 'root', 'dev')) {
    throw new Error('开发库结构已变化，请先复核演练范围。')
  }
  const path = backupDev()
  const contents = readFileSync(path)
  const checksum = readFileSync(path + '.sha256', 'utf8').trim()
  if (createHash('sha256').update(contents).digest('hex') !== checksum) throw new Error('备份校验不一致。')
  const dump = contents.toString('utf8')
  if (/^\s*(?:\/\*!\d+\s+)?(?:USE\b|DROP\b|TRUNCATE\b|DELETE\b|CREATE DATABASE\b|GRANT\b|SOURCE\b|\\)/im.test(dump)
      || (dump.match(/^CREATE TABLE /gm) ?? []).length !== tables.length) {
    throw new Error('备份不符合本地演练格式。')
  }

  const target = 'restore_' + new Date().toISOString().replace(/\D/g, '')
  // 不使用 IF NOT EXISTS。任何同名库都必须阻止导入。
  mysql('CREATE DATABASE weblog_' + target + ' CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;')
  console.log('[Weblog] 仅在全新库 weblog_' + target + ' 中演练，完成后将保留该库。')
  mysql(contents, 'root', target)
  if (pending(target, migrations()).length) throw new Error('演练库迁移记录不完整。')
  function signature(profile, table) {
    const sql = 'SHOW CREATE TABLE ' + table + '; SELECT COUNT(*) FROM ' + table +
      '; CHECKSUM TABLE ' + table + ' EXTENDED;'
    const rows = mysql(sql, 'root', profile).split(/\r?\n/)
    const digest = rows.pop().split('\t').pop()
    if (!/^\d+$/.test(digest)) throw new Error('无法校验数据表 ' + table + '。')
    return rows.join('\n') + '\n' + digest
  }
  for (const table of tables) {
    if (signature('dev', table) !== signature(target, table)) {
      throw new Error(table + ' 校验未通过，检查演练期间是否仍在写入。不要切换原库。')
    }
  }
  for (const account of envs) {
    try {
      mysql('SELECT id FROM weblog_' + target + '.article LIMIT 0;', account, account)
    } catch (error) {
      if (/ERROR (1142|1044)\b/.test(error.message)) continue
      throw error
    }
    throw new Error('应用账号可跨库读取演练数据，请核对权限。')
  }
  console.log('[Weblog] 演练成功。迁移历史、6 张表的结构、行数与内容校验相符，应用账号不能跨库读取。')
}

async function main(command) {
  switch (command) {
    case 'init': await initialize(); migrate(); verifySeparation(); break
    case 'migrate-test': migrate(true); checkSchema('test'); break
    case 'migrate': migrate(); verifySeparation(); break
    case 'start': await startDb(); console.log('[Weblog] MySQL 已启动，127.0.0.1:3307'); break
    case 'backup': backupDev(); break
    case 'rehearse': rehearse(); break
    case 'check': verifySeparation(); break
    case 'stop': await stopDb(); console.log('[Weblog] 本地 MySQL 已关闭。'); break
    default: throw new Error('用法为 node scripts/database.mjs init | start | migrate-test | migrate | check | backup | rehearse | stop')
  }
}

if (import.meta.main) main(process.argv[2]).catch(error => {
  console.error('[Weblog]', error.message)
  process.exitCode = 1
})
