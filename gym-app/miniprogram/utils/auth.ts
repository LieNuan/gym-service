/**
 * 登录相关：wx.login 取 code -> 换后端 token -> 落到本地存储
 * login() 内部有并发锁，多个请求同时发现登录失效也只会发起一次登录
 */
import { request, setReLoginHandler } from './request'
import {
  clearLoginState,
  getMember,
  getToken,
  saveLoginState,
  LoginResult,
} from './storage'

const wxLogin = (): Promise<string> => {
  return new Promise((resolve, reject) => {
    wx.login({
      success(res) {
        if (res.code) {
          resolve(res.code)
        } else {
          reject(new Error('获取微信登录 code 失败'))
        }
      },
      fail() {
        reject(new Error('微信登录失败'))
      },
    })
  })
}

let loginPromise: Promise<LoginResult> | null = null

export const login = (): Promise<LoginResult> => {
  if (loginPromise) {
    return loginPromise
  }
  loginPromise = wxLogin()
    .then((code) =>
      request<LoginResult>({
        url: '/api/app/auth/login',
        method: 'POST',
        data: { code },
        needToken: false,
        showError: false,
      })
    )
    .then((data) => {
      saveLoginState(data)
      return data
    })
    .finally(() => {
      loginPromise = null
    })
  return loginPromise
}

export const logout = () => {
  clearLoginState()
}

// 把重新登录的实现注入请求层，请求层遇到登录失效会自动调用
setReLoginHandler(login)

export { getMember, getToken }
