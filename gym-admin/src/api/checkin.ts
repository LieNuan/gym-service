import { request, cleanParams } from '@/utils/request'
import type { CheckinQuery, CheckinVO, PageResult } from './types'

/** 课程签到核销：按预约ID核销 */
export const checkinByBooking = (bookingId: number) => {
  return request<CheckinVO>({
    url: `/admin/checkin/booking/${bookingId}`,
    method: 'POST',
  })
}

/** 纯入场签到：前台报手机号核销 */
export const checkinEntry = (mobile: string) => {
  return request<CheckinVO>({
    url: '/admin/checkin/entry',
    method: 'POST',
    data: { mobile },
  })
}

export const pageCheckins = (query: CheckinQuery) => {
  return request<PageResult<CheckinVO>>({
    url: '/admin/checkin/page',
    method: 'GET',
    params: cleanParams({ ...query }),
  })
}
