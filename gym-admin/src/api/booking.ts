import { request, cleanParams } from '@/utils/request'
import type { BookingAdminQuery, BookingAdminVO, PageResult } from './types'

/** 管理端预约分页，签到核销时用来找待核销的预约 */
export const pageBookings = (query: BookingAdminQuery) => {
  return request<PageResult<BookingAdminVO>>({
    url: '/admin/booking/page',
    method: 'GET',
    params: cleanParams({ ...query }),
  })
}
