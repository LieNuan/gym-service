import { defineStore } from 'pinia'
import type { AdminLoginVO } from '@/api/types'

const TOKEN_KEY = 'gym_admin_token'
const ADMIN_KEY = 'gym_admin_info'

export interface AdminInfo {
  adminId: number
  username: string
  nickname: string
}

const readAdmin = (): AdminInfo | null => {
  try {
    return JSON.parse(localStorage.getItem(ADMIN_KEY) || 'null')
  } catch {
    return null
  }
}

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    admin: readAdmin(),
  }),
  getters: {
    isLoggedIn: (state) => !!state.token,
  },
  actions: {
    setLogin(data: AdminLoginVO) {
      this.token = data.token
      this.admin = {
        adminId: data.adminId,
        username: data.username,
        nickname: data.nickname,
      }
      localStorage.setItem(TOKEN_KEY, data.token)
      localStorage.setItem(ADMIN_KEY, JSON.stringify(this.admin))
    },
    clear() {
      this.token = ''
      this.admin = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(ADMIN_KEY)
    },
  },
})
