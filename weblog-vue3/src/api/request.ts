import axios from 'axios'

type Failure = 'http' | 'business' | 'network' | 'timeout' | 'invalid'

interface ApiResponse<T> {
  success: boolean
  data: T
  message: string | null
  errorCode: string | null
}

export class ApiError extends Error {
  constructor(
    readonly kind: Failure,
    message: string,
    readonly status?: number,
    readonly code?: string | null,
  ) {
    super(message)
  }
}

export function errorText(error: unknown) {
  return error instanceof ApiError ? error.message : '请求未完成，请稍后重试'
}

const http = axios.create({ baseURL: '/api', timeout: 10000, allowAbsoluteUrls: false })

const articleMessages: Record<string, string> = {
  '12001': '找不到这篇文章，请返回文章列表查看。',
  '12002': '这个文章地址已被使用，请换一个。',
  '12003': '其他页面已更新这篇文章。你的输入仍保留在这里，请先打开最新版本比对。',
  '12004': '文章状态已变化，请重新打开文章后再操作。',
  '12005': '发布前请填写正文。',
  '13001': '分类或标签已不存在，请刷新列表。',
  '13002': '这个名称已存在，请检查已停用的项目或换个名称。',
  '13003': '仍有关联文章，请先在文章中解除关联。',
  '13004': '该项目已被更新，请刷新列表后再操作。',
  '13005': '所选分类或标签已不可用，请刷新选项后重试。',
}

function httpMessage(status: number) {
  switch (status) {
    case 400: return '请求参数有误，请检查后重试'
    case 401: return '登录已失效，请重新登录'
    case 403: return '请求未获授权，请刷新后重试'
    case 429: return '操作过于频繁，请稍后再试'
    default: return '服务暂时不可用，请稍后重试'
  }
}

export async function request<T>(
  url: string,
  options: { method?: 'GET' | 'POST'; data?: unknown; headers?: Record<string, string>; signal?: AbortSignal } = {},
): Promise<T> {
  try {
    const { data, status } = await http.request<ApiResponse<T>>({ url, ...options })
    if (typeof data?.success !== 'boolean') {
      throw new ApiError('invalid', '服务响应格式异常，请稍后重试', status)
    }
    if (!data.success) {
      throw new ApiError('business', '请求未成功，请稍后重试', status, data.errorCode)
    }
    return data.data
  } catch (error) {
    // 不向页面或日志传递包含请求体和请求头的 AxiosError。
    if (!axios.isAxiosError(error)) throw error
    if (error.response) {
      const { status, data } = error.response
      const reason = status === 429 && data?.errorCode === '11005'
        ? '登录尝试过多，请在 5 分钟后重试'
        : articleMessages[data?.errorCode] ?? httpMessage(status)
      throw new ApiError('http', reason, status, data?.errorCode)
    }
    if (error.code === 'ECONNABORTED' || error.code === 'ETIMEDOUT') {
      throw new ApiError('timeout', '请求超时，请稍后重试')
    }
    throw new ApiError('network', '无法连接服务，请检查网络后重试')
  }
}
