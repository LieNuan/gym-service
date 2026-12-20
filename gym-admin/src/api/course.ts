import { request, cleanParams } from '@/utils/request'
import type {
  CourseCreateDTO,
  CourseQuery,
  CourseUpdateDTO,
  CourseVO,
  PageResult,
} from './types'

export const pageCourses = (query: CourseQuery) => {
  return request<PageResult<CourseVO>>({
    url: '/admin/course/page',
    method: 'GET',
    params: cleanParams({ ...query }),
  })
}

export const createCourse = (data: CourseCreateDTO) => {
  return request<number>({
    url: '/admin/course',
    method: 'POST',
    data,
  })
}

export const updateCourse = (id: number, data: CourseUpdateDTO) => {
  return request<CourseVO>({
    url: `/admin/course/${id}`,
    method: 'PUT',
    data,
  })
}

/** 下架课程：只改状态，不物理删除 */
export const offShelfCourse = (id: number) => {
  return request<CourseVO>({
    url: `/admin/course/${id}`,
    method: 'DELETE',
  })
}
