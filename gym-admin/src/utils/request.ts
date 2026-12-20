/**
 * Axios 封装
 * - baseURL 固定 /api，开发期由 Vite 代理到后端
 * - 请求头带 admin-token（后端管理端拦截器读的是裸 token，不加 Bearer 前缀）
 * - 统一解包后端 Result：code=1 返回 data，code=0 弹错误提示并 reject
 * - 登录失效（后端 msg 含「登录/登陆」）时清登录态并跳回登录页
 */
import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useAuthStore } from '@/stores/auth'

interface ApiResult<T> {
  code: number
  msg?: string
  data: T
}

const service = axios.create({
  baseURL: '/api',
  timeout: 15000,
})

service.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers['admin-token'] = auth.token
  }
  return config
})

service.interceptors.response.use(
  (response) => {
    const body = response.data as ApiResult<unknown>
    if (body && typeof body === 'object' && 'code' in body) {
      if (body.code === 1) {
        return body.data as never
      }
      const message = body.msg || '操作失败'
      if (/登录|登陆/.test(message)) {
        useAuthStore().clear()
        const current = router.currentRoute.value
        if (current.path !== '/login') {
          router.replace({ path: '/login', query: { redirect: current.fullPath } })
        }
      }
      ElMessage.error(message)
      return Promise.reject(new Error(message))
    }
    return body as never
  },
  (error) => {
    const message = error.response?.status
      ? `请求失败（${error.response.status}）`
      : '网络异常，请检查后端服务是否启动'
    ElMessage.error(message)
    return Promise.reject(new Error(message))
  },
)

/**
 * 发起请求，直接拿到解包后的 data
 */
export const request = <T>(config: AxiosRequestConfig): Promise<T> => {
  // 响应拦截器已把 Result 解包成 data，这里直接断言成业务类型
  return service.request(config) as unknown as Promise<T>
}

/** 过滤掉 undefined / null / 空串，避免 GET 查询把空条件传给后端 */
export const cleanParams = (params: Record<string, unknown>): Record<string, unknown> => {
  const result: Record<string, unknown> = {}
  Object.entries(params).forEach(([key, value]) => {
    if (value === undefined || value === null || value === '') {
      return
    }
    result[key] = value
  })
  return result
}
