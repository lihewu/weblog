import { spawnSync } from 'node:child_process'
import { existsSync } from 'node:fs'
import { createInterface } from 'node:readline/promises'
import { Writable } from 'node:stream'
import { jar, java } from './backend.mjs'
import { appPassword, checkSchema, verifyDb } from './database.mjs'
import { localEnvironment } from './build-backend.mjs'

async function manage() {
  if (!process.stdin.isTTY || !process.stdout.isTTY) throw new Error('请在本机交互终端中运行管理员脚本。')
  if (!existsSync(jar)) throw new Error('尚未打包，请先运行 node scripts/build-backend.mjs。')
  verifyDb()
  checkSchema('dev')
  let hidden = false
  const output = new Writable({
    write(chunk, _encoding, done) {
      if (!hidden) process.stdout.write(chunk)
      done()
    },
  })
  const reader = createInterface({ input: process.stdin, output, terminal: true, historySize: 0 })
  reader.on('SIGINT', () => { reader.close(); process.exitCode = 1 })
  async function secret(prompt) {
    process.stdout.write(prompt)
    hidden = true
    try { return await reader.question('') }
    finally { hidden = false; process.stdout.write('\n') }
  }
  try {
    const choice = process.argv[2] ?? (await reader.question('1 初始化首位管理员   2 重置已有账号密码   其他键取消\n选择后回车：')).trim()
    const init = choice === '1' || choice === 'init'
    if (!init && choice !== '2' && choice !== 'reset') return
    const username = (await reader.question('用户名（3～48 位英文字母、数字、点、横线或下划线）：')).trim()
    if (!/^[A-Za-z0-9._-]{3,48}$/.test(username)) throw new Error('用户名格式有误。')
    const nickname = init ? (await reader.question('显示昵称（直接回车使用用户名）：')).trim() || username : ''
    if (nickname.length > 60) throw new Error('昵称不能超过 60 个字符。')
    if (!init && await reader.question('将更换密码并使已有会话失效，输入 RESET 确认：') !== 'RESET') return
    console.log('请使用独立长密码，至少 12 个字符，UTF-8 不超过 72 字节。输入不显示。')
    const password = await secret('新密码：')
    if (Array.from(password).length < 12 || !password.trim() || Buffer.byteLength(password) > 72 || /\p{Cc}/u.test(password)) {
      throw new Error('密码长度或字符不符合要求。')
    }
    if (password !== await secret('再次输入：')) throw new Error('两次密码不一致。')
    reader.close()
    const result = spawnSync(java, ['-jar', jar, init ? 'admin-init' : 'admin-reset',
      '--spring.profiles.active=dev', '--spring.main.banner-mode=off', '--logging.level.root=WARN'],
    { env: { ...localEnvironment(), WEBLOG_DEV_DB_PASSWORD: appPassword('dev') },
      input: [username, nickname, password, ''].join('\n'), windowsHide: true, stdio: ['pipe', 'ignore', 'ignore'] })
    if (result.status === 2) throw new Error(init ? '初始化未完成。若已建号，请用重置入口。' : '重置未完成，请检查用户名。')
    if (result.status !== 0) throw new Error('操作失败，请检查数据库及 JDK 17，并确认已重新打包。')
    console.log(init ? '首位管理员已创建，可以登录。' : '密码已更新，请重新登录。')
  } finally {
    reader.close()
  }
}

manage().catch(error => { console.error('[Weblog]', error.message); process.exitCode = 1 })
