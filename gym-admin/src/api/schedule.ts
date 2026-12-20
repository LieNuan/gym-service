import { request, cleanParams } from '@/utils/request'
import type {
  PageResult,
  ScheduleBatchCreateDTO,
  ScheduleBatchResultVO,
  ScheduleCreateDTO,
  ScheduleQuery,
  ScheduleVO,
} from './types'

export const pageSchedules = (query: ScheduleQuery) => {
  return request<PageResult<ScheduleVO>>({
    url: '/admin/schedule/page',
    method: 'GET',
    params: cleanParams({ ...query }),
  })
}

export const createSchedule = (data: ScheduleCreateDTO) => {
  return request<ScheduleVO>({
    url: '/admin/schedule',
    method: 'POST',
    data,
  })
}

export const batchCreateSchedules = (data: ScheduleBatchCreateDTO) => {
  return request<ScheduleBatchResultVO>({
    url: '/admin/schedule/batch',
    method: 'POST',
    data,
  })
}

/** 取消排期：只改状态，不物理删除 */
export const cancelSchedule = (id: number) => {
  return request<ScheduleVO>({
    url: `/admin/schedule/${id}`,
    method: 'DELETE',
  })
}
