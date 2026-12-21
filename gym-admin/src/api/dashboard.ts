import { request } from '@/utils/request'
import type { DashboardStatsVO } from './types'

/** 首页统计数据：会员、今日预约/签到、课程数、近 7 天预约趋势、会员类型分布 */
export const getDashboardStats = () => {
  return request<DashboardStatsVO>({
    url: '/admin/dashboard/stats',
    method: 'GET',
  })
}
