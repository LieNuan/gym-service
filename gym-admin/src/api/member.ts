import { request, cleanParams } from '@/utils/request'
import type {
  MemberCreateDTO,
  MemberQuery,
  MemberRenewDTO,
  MemberVO,
  PageResult,
} from './types'

export const pageMembers = (query: MemberQuery) => {
  return request<PageResult<MemberVO>>({
    url: '/admin/member/page',
    method: 'GET',
    params: cleanParams({ ...query }),
  })
}

export const getMemberByMobile = (mobile: string) => {
  return request<MemberVO>({
    url: `/admin/member/${encodeURIComponent(mobile)}`,
    method: 'GET',
  })
}

export const createMember = (data: MemberCreateDTO) => {
  return request<number>({
    url: '/admin/member',
    method: 'POST',
    data,
  })
}

export const renewMember = (id: number, data: MemberRenewDTO) => {
  return request<void>({
    url: `/admin/member/${id}/renew`,
    method: 'PUT',
    data,
  })
}

export const cancelMember = (mobile: string) => {
  return request<void>({
    url: `/admin/member/${encodeURIComponent(mobile)}/cancel`,
    method: 'PUT',
  })
}
