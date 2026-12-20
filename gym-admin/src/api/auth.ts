import { request } from '@/utils/request'
import type { AdminLoginDTO, AdminLoginVO } from './types'

export const login = (data: AdminLoginDTO) => {
  return request<AdminLoginVO>({
    url: '/admin/auth/login',
    method: 'POST',
    data,
  })
}
