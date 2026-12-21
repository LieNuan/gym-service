/**
 * 请求封装
 * - 统一拼接 baseUrl、统一带 authorization 头
 * - 统一解包后端 Result：code=1 返回 data，code=0 抛出带 msg 的错误
 * - 登录失效（后端 msg 含「登录/登陆」）时清本地登录态，触发重新登录并重放一次
 * - 后端拦截器读的是裸 token，所以 header 里不要拼 Bearer 前缀
 */
import { baseUrl } from '../config/env'
import { clearLoginState, getToken } from './storage'

export interface ApiError extends Error {
  /** 是否为登录态失效导致的错误 */
  isAuthError?: boolean
}

export interface RequestOptions {
  url: string
  method?: 'GET' | 'POST' | 'PUT' | 'DELETE'
  data?: Record<string, any>
  /** 是否携带 token，默认 true */
  needToken?: boolean
  /** 是否展示 loading，默认 false */
  loading?: boolean
  loadingText?: string
  /** 超时时间（毫秒），默认 10000，AI 对话等慢接口可单独调大 */
  timeout?: number
  /** 失败时是否自动 toast，默认 true */
  showError?: boolean
  /** 内部标记：已重放过一次，避免无限重试 */
  retried?: boolean
}

interface ApiResult<T> {
  code: number
  msg?: string
  data: T
}

/** 后端登录失效类提示文案的识别规则 */
const AUTH_MSG_REG = /登录|登陆/

let reLoginHandler: (() => Promise<unknown>) | null = null

/** 由 auth 模块注入「重新登录」的实现，避免 request 与 auth 循环依赖 */
export const setReLoginHandler = (handler: () => Promise<unknown>) => {
  reLoginHandler = handler
}

// loading 计数，避免并发请求时互相 hideLoading
let loadingCount = 0
const showLoading = (title: string) => {
  loadingCount += 1
  if (loadingCount === 1) {
    wx.showLoading({ title, mask: true })
  }
}
const hideLoading = () => {
  loadingCount = Math.max(0, loadingCount - 1)
  if (loadingCount === 0) {
    wx.hideLoading()
  }
}

const makeError = (message: string): ApiError => {
  return new Error(message) as ApiError
}

const doRequest = <T>(options: RequestOptions): Promise<T> => {
  const {
    url,
    method = 'GET',
    data,
    needToken = true,
    loading = false,
    loadingText = '加载中...',
    timeout = 10000,
  } = options

  if (loading) {
    showLoading(loadingText)
  }

  return new Promise<T>((resolve, reject) => {
    const header: Record<string, string> = {
      'Content-Type': 'application/json',
    }
    if (needToken) {
      const token = getToken()
      if (token) {
        header.authorization = token
      }
    }

    wx.request({
      url: baseUrl + url,
      method,
      data,
      header,
      timeout,
      success(res) {
        const body = res.data as ApiResult<T>
        if (res.statusCode !== 200 || !body || typeof body !== 'object') {
          reject(makeError('网络异常，请稍后重试'))
          return
        }
        if (body.code === 1) {
          resolve(body.data)
          return
        }
        const err = makeError(body.msg || '操作失败')
        if (needToken && AUTH_MSG_REG.test(err.message)) {
          err.isAuthError = true
          clearLoginState()
        }
        reject(err)
      },
      fail() {
        reject(makeError('网络异常，请检查网络或后端服务是否启动'))
      },
      complete() {
        if (loading) {
          hideLoading()
        }
      },
    })
  })
}

export const request = <T>(options: RequestOptions): Promise<T> => {
  return doRequest<T>(options)
    .catch((err: ApiError) => {
      // 登录失效：重新登录后重放一次原请求
      if (err.isAuthError && reLoginHandler && !options.retried) {
        return Promise.resolve(reLoginHandler()).then(() =>
          doRequest<T>({ ...options, retried: true })
        )
      }
      throw err
    })
    .catch((err: ApiError) => {
      if (options.showError !== false && !err.isAuthError) {
        wx.showToast({ title: err.message || '操作失败', icon: 'none' })
      }
      throw err
    })
}
