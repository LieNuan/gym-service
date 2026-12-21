// 后端接口类型定义，字段与 gym-pojo 中的 DTO / VO 一一对应

export interface PageResult<T> {
  records: T[]
  current: number
  pageSize: number
  total: number
  pages: number
}

// ---------- 认证 ----------

export interface AdminLoginDTO {
  username: string
  password: string
}

export interface AdminLoginVO {
  adminId: number
  username: string
  nickname: string
  token: string
}

// ---------- 会员 ----------

export interface MemberVO {
  id: number
  memberNo: string | null
  nickname: string
  avatarUrl: string
  mobile: string | null
  gender: number
  height: number | null
  targetWeight: number | null
  memberType: number
  memberTypeName: string
  cardExpireDate: string | null
  remainDays: number | null
  status: number
  statusName: string
}

export interface MemberQuery {
  page: number
  pageSize: number
  keyword?: string
  memberType?: number | null
  status?: number | null
}

export interface MemberCreateDTO {
  mobile: string
  memberType: number
  cardStartDate?: string
  cardExpireDate?: string
  remark?: string
}

export interface MemberRenewDTO {
  memberType: number
  remark?: string
}

// ---------- 教练 ----------

export interface CoachVO {
  id: number
  name: string
  avatarUrl: string
  gender: number
  mobile: string | null
  title: string
  specialty: string
  intro: string
  teachYears: number
  status: number
  statusName: string
  sort: number
  remark: string
  createdAt: string
  updatedAt: string
}

export interface CoachQuery {
  page: number
  pageSize: number
  keyword?: string
  status?: number | null
}

export interface CoachCreateDTO {
  name: string
  avatarUrl?: string
  gender?: number
  mobile?: string
  title?: string
  specialty?: string
  intro?: string
  teachYears?: number
  sort?: number
  remark?: string
}

export interface CoachUpdateDTO extends CoachCreateDTO {
  status?: number
}

// ---------- 课程 ----------

export interface CourseVO {
  id: number
  name: string
  type: number
  typeName: string
  coachId: number | null
  coachName: string | null
  coverUrl: string
  duration: number
  capacity: number
  price: number
  level: number
  levelName: string
  description: string
  status: number
  statusName: string
  sort: number
  createdAt: string
  updatedAt: string
}

export interface CourseQuery {
  page: number
  pageSize: number
  keyword?: string
  type?: number | null
  coachId?: number | null
  level?: number | null
  status?: number | null
}

export interface CourseCreateDTO {
  name: string
  type: number
  coachId?: number | null
  coverUrl?: string
  duration?: number
  capacity?: number
  price?: number
  level?: number
  description?: string
  sort?: number
}

export interface CourseUpdateDTO extends CourseCreateDTO {
  status?: number
}

// ---------- 排期 ----------

export interface ScheduleVO {
  scheduleId: number
  courseId: number
  courseType: number
  courseTypeName: string
  coachId: number
  courseName: string
  coachName: string
  startTime: string
  endTime: string
  capacity: number
  bookedCount: number
  room: string
  status: number
  statusName: string
  remark: string
  createdAt: string
  updatedAt: string
}

export interface ScheduleQuery {
  page: number
  pageSize: number
  date?: string
  courseId?: number | null
  coachId?: number | null
  status?: number | null
}

export interface ScheduleCreateDTO {
  courseId?: number
  startTime: string
  coachId?: number | null
  capacity?: number | null
  room?: string
  remark?: string
}

export interface ScheduleBatchCreateDTO {
  courseId?: number
  startDate: string
  daysOfWeek?: number[]
  startTimes: string[]
  coachId?: number | null
  capacity?: number | null
  room?: string
}

export interface ScheduleBatchResultVO {
  createdCount: number
  skippedCount: number
  skipReasons: string[]
}

// ---------- 预约（管理端） ----------

export interface BookingAdminVO {
  bookingId: number
  memberId: number
  memberNo: string | null
  nickname: string | null
  mobile: string | null
  scheduleId: number
  courseId: number | null
  courseTypeName: string | null
  courseName: string | null
  coachName: string | null
  startTime: string | null
  endTime: string | null
  room: string | null
  status: number
  statusName: string
  createdAt: string
}

export interface BookingAdminQuery {
  page: number
  pageSize: number
  date?: string
  courseId?: number | null
  mobile?: string
  status?: number | null
}

// ---------- 签到 ----------

export interface CheckinVO {
  id: number
  memberId: number
  nickname: string | null
  mobile: string | null
  bookingId: number | null
  scheduleId: number | null
  courseName: string | null
  coachName: string | null
  startTime: string | null
  endTime: string | null
  checkinType: number
  checkinTypeName: string
  checkinTime: string
}

export interface CheckinQuery {
  page: number
  pageSize: number
  mobile?: string
  checkinType?: number | null
  date?: string
}

// ---------- 首页统计 ----------

export interface DashboardTrendVO {
  date: string
  count: number
}

export interface MemberTypeStatVO {
  memberType: number
  memberTypeName: string
  count: number
}

export interface DashboardStatsVO {
  memberTotal: number
  activeMemberCount: number
  todayBookingCount: number
  todayCheckinCount: number
  courseCount: number
  bookingTrend: DashboardTrendVO[]
  memberTypeDistribution: MemberTypeStatVO[]
}
