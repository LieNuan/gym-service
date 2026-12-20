// pages/index/index.ts
import { request } from '../../utils/request'
import { getToken } from '../../utils/storage'
import { MemberProfile, loadProfile, getCachedProfile } from '../../utils/member'
import { WEEK_LABELS, formatDateValue, formatClock, parseDateTime } from '../../utils/util'

/** 与后端 ScheduleVO 对齐 */
interface ScheduleItem {
  scheduleId: number
  courseName: string
  courseTypeName: string
  coachName: string
  room: string
  startTime: string
  endTime: string
  capacity: number
  bookedCount: number
  status: number
}

/** 首页今日课程卡片 */
interface TodayCourse {
  scheduleId: number
  courseName: string
  typeName: string
  coachName: string
  timeText: string
  room: string
  statusText: string
  disabled: boolean
}

/** 与后端 AppCoachVO 对齐，只取首页展示需要的字段 */
interface CoachItem {
  id: number
  name: string
  avatarUrl: string
  title: string
  specialty: string
}

interface HomeCoach extends CoachItem {
  initial: string
}

interface MenuItem {
  key: string
  badge: string
  title: string
  desc: string
  action: string
}

interface TapEvent {
  currentTarget: {
    dataset: Record<string, any>
  }
}

type MemberState = 'active' | 'none' | 'expired' | 'frozen'

Page({
  data: {
    greeting: '欢迎来到 24hFitness',
    subTitle: '24 小时自助健身，随时开练',
    dateText: '',
    profile: null as MemberProfile | null,
    memberTitle: '欢迎来到 24hFitness',
    memberDesc: '登录后查看会员卡与预约记录',
    memberAction: '去登录',
    memberState: 'none' as MemberState,
    courses: [] as TodayCourse[],
    courseLoaded: false,
    coaches: [] as HomeCoach[],
    coachLoaded: false,
    menus: [
      { key: 'course', badge: '课', title: '课程排期', desc: '团课与私教', action: 'course' },
      { key: 'booking', badge: '约', title: '我的预约', desc: '记录与取消', action: 'booking' },
      { key: 'coach', badge: '教', title: '教练团队', desc: '认识你的教练', action: 'coach' },
      { key: 'mine', badge: '卡', title: '会员卡', desc: '到期与续费', action: 'mine' },
    ] as MenuItem[],
  },

  onLoad() {
    const now = new Date()
    this.setData({
      dateText: `${now.getMonth() + 1}月${now.getDate()}日 ${WEEK_LABELS[now.getDay()]}`,
    })
  },

  onShow() {
    this.syncGreeting()
    this.refreshData()
  },

  onPullDownRefresh() {
    this.refreshData().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  syncGreeting() {
    const app = getApp<IAppOption>()
    const nickname = app.globalData.nickname
    this.setData({
      greeting: nickname ? `欢迎回来，${nickname}` : '欢迎来到 24hFitness',
    })
  },

  async refreshData() {
    await Promise.all([this.loadMember(), this.loadCourses(), this.loadCoaches()])
  },

  /** 会员卡概览：优先展示最新接口数据，接口失败时退回本地缓存 */
  async loadMember() {
    if (!getToken()) {
      this.applyMemberView(null)
      return
    }
    try {
      const profile = await loadProfile(true)
      this.applyMemberView(profile)
      const app = getApp<IAppOption>()
      app.globalData.memberId = profile.id
      app.globalData.nickname = profile.nickname || app.globalData.nickname
      app.globalData.avatarUrl = profile.avatarUrl || app.globalData.avatarUrl
      this.syncGreeting()
    } catch (err) {
      this.applyMemberView(getCachedProfile())
    }
  },

  applyMemberView(profile: MemberProfile | null) {
    if (!profile) {
      this.setData({
        profile: null,
        memberTitle: '欢迎来到 24hFitness',
        memberDesc: '登录后查看会员卡与预约记录',
        memberAction: '去登录',
        memberState: 'none',
      })
      return
    }

    let memberTitle = ''
    let memberDesc = ''
    let memberAction = '查看详情'
    let memberState: MemberState = 'none'

    if (profile.status === 1) {
      memberTitle = '账号已被冻结'
      memberDesc = '请联系前台工作人员处理后再使用'
      memberAction = '查看详情'
      memberState = 'frozen'
    } else if (profile.status === 3) {
      memberTitle = '账号已注销'
      memberDesc = '感谢你曾经在这里流过的汗'
      memberAction = '查看详情'
      memberState = 'frozen'
    } else if (profile.memberType > 0 && profile.remainDays > 0) {
      memberTitle = `${profile.memberTypeName}会员 · ${profile.statusName}`
      memberDesc = `有效期至 ${profile.cardExpireDate}，剩余 ${profile.remainDays} 天`
      memberAction = '会员卡'
      memberState = 'active'
    } else if (profile.memberType <= 0) {
      memberTitle = '还不是会员'
      memberDesc = '开通会员后即可预约课程、选择教练'
      memberAction = '立即开通'
      memberState = 'none'
    } else {
      memberTitle = `${profile.memberTypeName}已到期`
      memberDesc = `${profile.cardExpireDate} 已到期，续费后继续畅练`
      memberAction = '立即续费'
      memberState = 'expired'
    }

    this.setData({
      profile,
      memberTitle,
      memberDesc,
      memberAction,
      memberState,
    })
  },

  async loadCourses() {
    try {
      const date = formatDateValue(new Date())
      const list = await request<ScheduleItem[]>({
        url: '/api/app/courses',
        data: { date },
        showError: false,
      })
      const now = Date.now()
      const courses: TodayCourse[] = list.map((item) => {
        const remain = Math.max(0, (item.capacity || 0) - (item.bookedCount || 0))
        const end = parseDateTime(item.endTime)
        // 后端已经把结束的排期标成 2，这里再兜底判断一次，避免跨天边界展示可预约
        const finished = item.status === 2 || (!!end && end.getTime() <= now)
        let statusText = '可预约'
        if (finished) {
          statusText = '已结束'
        } else if (item.status === 1) {
          statusText = '已取消'
        } else if (remain <= 0) {
          statusText = '已满'
        }
        return {
          scheduleId: item.scheduleId,
          courseName: item.courseName,
          typeName: item.courseTypeName || '',
          coachName: item.coachName || '',
          timeText: `${formatClock(item.startTime)} - ${formatClock(item.endTime)}`,
          room: item.room || '',
          statusText,
          disabled: finished || item.status !== 0 || remain <= 0,
        }
      })
      this.setData({ courses: courses.slice(0, 4), courseLoaded: true })
    } catch (err) {
      this.setData({ courses: [], courseLoaded: true })
    }
  },

  async loadCoaches() {
    try {
      const list = await request<CoachItem[]>({
        url: '/api/app/coach',
        showError: false,
      })
      const coaches: HomeCoach[] = list.slice(0, 6).map((item) => ({
        ...item,
        initial: item.name ? item.name.slice(0, 1) : '教',
      }))
      this.setData({ coaches, coachLoaded: true })
    } catch (err) {
      this.setData({ coaches: [], coachLoaded: true })
    }
  },

  handleMenuTap(e: TapEvent) {
    const action = e.currentTarget.dataset.action as string
    if (action === 'coach') {
      this.goCoach()
      return
    }
    if (action === 'booking') {
      wx.switchTab({ url: '/pages/booking/booking' })
      return
    }
    if (action === 'mine') {
      this.goMine()
      return
    }
    this.goCourse()
  },

  goCourse() {
    wx.switchTab({ url: '/pages/course/course' })
  },

  goMine() {
    wx.switchTab({ url: '/pages/mine/mine' })
  },

  goCoach() {
    wx.navigateTo({ url: '/pages/coach/coach' })
  },
})
