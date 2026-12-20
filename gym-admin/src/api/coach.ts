import { request, cleanParams } from '@/utils/request'
import type {
  CoachCreateDTO,
  CoachQuery,
  CoachUpdateDTO,
  CoachVO,
  PageResult,
} from './types'

export const pageCoaches = (query: CoachQuery) => {
  return request<PageResult<CoachVO>>({
    url: '/admin/coach/page',
    method: 'GET',
    params: cleanParams({ ...query }),
  })
}

export const createCoach = (data: CoachCreateDTO) => {
  return request<CoachVO>({
    url: '/admin/coach',
    method: 'POST',
    data,
  })
}

export const updateCoach = (id: number, data: CoachUpdateDTO) => {
  return request<CoachVO>({
    url: `/admin/coach/${id}`,
    method: 'PUT',
    data,
  })
}

/** 教练离职：只改状态，不物理删除 */
export const resignCoach = (id: number) => {
  return request<CoachVO>({
    url: `/admin/coach/${id}`,
    method: 'DELETE',
  })
}
