import { ApiError, request } from './request'

export interface Admin {
  id: number | string
  username: string
  nickname: string
}

interface Csrf {
  headerName: string
  token: string
}

function readAdmin(data: Admin): Admin {
  if (
    !(Number.isSafeInteger(data?.id) || (typeof data?.id === 'string' && data.id.trim())) ||
    typeof data.username !== 'string' || !data.username.trim() ||
    typeof data.nickname !== 'string'
  ) {
    throw new ApiError('invalid', '用户信息异常，请重新登录')
  }
  return { id: data.id, username: data.username, nickname: data.nickname }
}

export async function currentAdmin() {
  return readAdmin(await request<Admin>('/admin/user/info'))
}

// 每次写操作前重新获取令牌，不跨登录、退出复用。
export async function post<T>(url: string, data?: unknown) {
  const csrf = await request<Csrf>('/admin/csrf')
  if (
    typeof csrf?.headerName !== 'string' || !/^X-(?:CSRF|XSRF)-TOKEN$/i.test(csrf.headerName) ||
    typeof csrf.token !== 'string' || !csrf.token
  ) {
    throw new ApiError('invalid', '无法验证请求，请刷新后重试')
  }
  return request<T>(url, { method: 'POST', data, headers: { [csrf.headerName]: csrf.token } })
}

export async function login(username: string, password: string) {
  try {
    return readAdmin(await post<Admin>('/admin/login', { username, password }))
  } catch (error) {
    if (error instanceof ApiError && error.status === 401) {
      throw new ApiError('http', '用户名或密码错误', 401)
    }
    throw error
  }
}

export function logout() {
  return post<null>('/admin/logout')
}
