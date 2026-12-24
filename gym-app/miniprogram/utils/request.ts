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

/** 分块请求任务（当前 typings 未包含 onChunkReceived，这里补充声明） */
interface ChunkedRequestTask {
  onChunkReceived?: (callback: (res: { data: ArrayBuffer }) => void) => void
}

export interface StreamRequestOptions {
  url: string
  method?: 'GET' | 'POST'
  data?: Record<string, any>
  /** 是否携带 token，默认 true */
  needToken?: boolean
  /** 超时时间（毫秒），默认 60000 */
  timeout?: number
  /** 收到一段 SSE 数据时触发，event 为事件名，默认 message */
  onMessage: (data: string, event: string) => void
  /** 流异常结束时触发 */
  onError: (message: string) => void
  /** 流正常结束时触发 */
  onDone: () => void
  /** 内部标记：已重放过一次，避免无限重试 */
  retried?: boolean
}

export interface StreamHandle {
  /** 主动中断流式请求 */
  abort: () => void
}

/** 手动做 UTF-8 解码，保留末尾不完整的字节序列，避免分块截断中文导致乱码 */
const decodeUtf8Chunk = (
  bytes: Uint8Array,
  pending: number[]
): { text: string; pending: number[] } => {
  const all = pending.concat(Array.from(bytes))
  const chars: string[] = []
  let i = 0
  while (i < all.length) {
    const first = all[i]
    let need = 0
    let code = 0
    if (first < 0x80) {
      need = 1
      code = first
    } else if ((first & 0xe0) === 0xc0) {
      need = 2
      code = first & 0x1f
    } else if ((first & 0xf0) === 0xe0) {
      need = 3
      code = first & 0x0f
    } else if ((first & 0xf8) === 0xf0) {
      need = 4
      code = first & 0x07
    } else {
      i += 1
      continue
    }
    if (i + need > all.length) {
      break
    }
    for (let j = 1; j < need; j++) {
      code = (code << 6) | (all[i + j] & 0x3f)
    }
    chars.push(String.fromCodePoint(code))
    i += need
  }
  return { text: chars.join(''), pending: all.slice(i) }
}

/**
 * SSE 流式请求
 * - wx.request 开启 enableChunked，通过 onChunkReceived 逐块接收
 * - 自动解析 SSE 帧（event/data）并按事件回调业务层
 * - 登录失效时清登录态，重新登录后重放一次
 */
export const streamRequest = (options: StreamRequestOptions): StreamHandle => {
  const { url, method = 'POST', data, needToken = true, timeout = 60000 } = options
  let task: WechatMiniprogram.RequestTask | null = null
  let aborted = false
  let finished = false
  let retried = !!options.retried

  const connect = () => {
    let sawEvent = false
    let pendingBytes: number[] = []
    let buffer = ''

    const fail = (message: string) => {
      if (finished) {
        return
      }
      const handler = reLoginHandler
      if (needToken && AUTH_MSG_REG.test(message)) {
        clearLoginState()
        if (handler && !retried) {
          retried = true
          Promise.resolve(handler())
            .then(() => {
              if (!aborted) {
                connect()
              }
            })
            .catch(() => {
              finished = true
              options.onError(message)
            })
          return
        }
      }
      finished = true
      options.onError(message)
    }

    const emitEvent = (event: string, payload: string) => {
      if (finished) {
        return
      }
      if (event === 'error') {
        finished = true
        options.onError(payload || 'AI 助手暂时无法回复，请稍后重试')
        return
      }
      if (event === 'done') {
        finished = true
        options.onDone()
        return
      }
      sawEvent = true
      options.onMessage(payload, event)
    }

    const parseFrames = () => {
      buffer = buffer.replace(/\r\n/g, '\n')
      let index = buffer.indexOf('\n\n')
      while (index !== -1) {
        const frame = buffer.slice(0, index)
        buffer = buffer.slice(index + 2)
        let event = 'message'
        const dataLines: string[] = []
        frame.split('\n').forEach((line) => {
          if (line.startsWith('event:')) {
            event = line.slice(6).trim()
          } else if (line.startsWith('data:')) {
            // Spring 的 SseEmitter 冒号后不加空格，直接截取以保留原始内容
            dataLines.push(line.slice(5))
          }
        })
        if (dataLines.length > 0 || event !== 'message') {
          emitEvent(event, dataLines.join('\n'))
        }
        index = buffer.indexOf('\n\n')
      }
    }

    const header: Record<string, string> = {
      'Content-Type': 'application/json',
    }
    if (needToken) {
      const token = getToken()
      if (token) {
        header.authorization = token
      }
    }

    const requestOption: WechatMiniprogram.RequestOption & { enableChunked: boolean } = {
      url: baseUrl + url,
      method,
      data,
      header,
      timeout,
      enableChunked: true,
      success(res) {
        if (aborted || finished) {
          return
        }
        if (!sawEvent) {
          // 非 SSE 响应（例如拦截器、全局异常处理器返回的 Result JSON）
          const text = (buffer || (typeof res.data === 'string' ? res.data : '')).trim()
          if (text) {
            try {
              const body = JSON.parse(text) as ApiResult<unknown>
              fail(body.msg || '操作失败')
              return
            } catch (e) {
              // 不是 JSON 就按网络异常处理
            }
          }
          fail('网络异常，请稍后重试')
          return
        }
        // 流返回过内容但没收到 done 事件，按正常结束处理已生成的部分
        finished = true
        options.onDone()
      },
      fail() {
        if (aborted || finished) {
          return
        }
        finished = true
        options.onError('网络异常，请检查网络或后端服务是否启动')
      },
    }

    task = wx.request(requestOption)

    const chunkTask = task as unknown as ChunkedRequestTask
    if (chunkTask.onChunkReceived) {
      chunkTask.onChunkReceived((res) => {
        if (aborted || finished) {
          return
        }
        const decoded = decodeUtf8Chunk(new Uint8Array(res.data), pendingBytes)
        pendingBytes = decoded.pending
        if (!decoded.text) {
          return
        }
        buffer += decoded.text
        parseFrames()
      })
    }
  }

  connect()

  return {
    abort() {
      aborted = true
      finished = true
      if (task) {
        task.abort()
      }
    },
  }
}
