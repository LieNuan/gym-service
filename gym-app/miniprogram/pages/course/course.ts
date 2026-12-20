// pages/course/course.ts
import { request } from '../../utils/request'
import { ensureMember } from '../../utils/member'
import { getToken } from '../../utils/storage'
import { WEEK_LABELS, formatDateValue, parseDateTime, formatClock } from '../../utils/util'

/** 与后端排期查询接口返回字段对齐 */
interface CourseScheduleItem {
  scheduleId: number
  courseId: number
  courseType: number
  courseTypeName: string
  coachName: string
  courseName: string
  startTime: string
  endTime: string
  capacity: number
  bookedCount: number
  room: string
  status: number
  remark: string
}

/** 页面展示用，额外算好剩余名额、时间文案和已预约标记 */
interface CourseCard extends CourseScheduleItem {
  timeText: string
  durationText: string
  roomText: string
  remain: number
  booked: boolean
  statusText: string
  statusType: 'ok' | 'booked' | 'dim'
}

interface DateItem {
  label: string
  value: string
  day: string
}

interface TapEvent {
  currentTarget: {
    dataset: Record<string, any>
  }
}

/** 排期状态文案，与后端约定：0 正常 1 已取消 2 已结束 */
const STATUS_TEXT: Record<number, string> = {
  0: '可预约',
  1: '已取消',
  2: '已结束',
}

/** 生成从今天起 7 天的日期条 */
const buildDates = (): DateItem[] => {
  const dates: DateItem[] = []
  const today = new Date()
  for (let i = 0; i < 7; i++) {
    const date = new Date(today.getFullYear(), today.getMonth(), today.getDate() + i)
    let label = WEEK_LABELS[date.getDay()]
    if (i === 0) {
      label = '今天'
    } else if (i === 1) {
      label = '明天'
    }
    dates.push({
      label,
      value: formatDateValue(date),
      day: `${date.getMonth() + 1}/${date.getDate()}`,
    })
  }
  return dates
}

/** 课程时长文案，如 60 分钟 */
const buildDurationText = (startTime: string, endTime: string): string => {
  const start = parseDateTime(startTime)
  const end = parseDateTime(endTime)
  if (!start || !end) {
    return ''
  }
  const minutes = Math.round((end.getTime() - start.getTime()) / 60000)
  return minutes > 0 ? `${minutes} 分钟` : ''
}

const toCard = (item: CourseScheduleItem, bookedIds: number[]): CourseCard => {
  const booked = bookedIds.indexOf(item.scheduleId) >= 0
  const remain = Math.max(0, (item.capacity || 0) - (item.bookedCount || 0))
  let statusText = STATUS_TEXT[item.status] || '可预约'
  let statusType: 'ok' | 'booked' | 'dim' = 'dim'
  if (item.status === 0) {
    if (booked) {
      statusText = '已预约'
      statusType = 'booked'
    } else if (remain <= 0) {
      statusText = '已满'
    } else {
      statusType = 'ok'
    }
  }
  return {
    ...item,
    booked,
    remain,
    statusText,
    statusType,
    roomText: item.room || '待定',
    durationText: buildDurationText(item.startTime, item.endTime),
    timeText: `${formatClock(item.startTime)} - ${formatClock(item.endTime)}`,
  }
}

/** 预约确认弹窗 */
const confirmBooking = (card: CourseCard): Promise<boolean> => {
  const lines = [
    `${card.courseName}${card.courseTypeName ? '（' + card.courseTypeName + '）' : ''}`,
    `${card.timeText}${card.durationText ? ' · ' + card.durationText : ''}`,
    `教练：${card.coachName || '待定'}`,
    `地点：${card.roomText}`,
    `剩余 ${card.remain} 个名额`,
  ]
  return new Promise((resolve) => {
    wx.showModal({
      title: '确认预约',
      content: lines.join('\n'),
      confirmText: '确认预约',
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false),
    })
  })
}

Page({
  data: {
    dates: [] as DateItem[],
    activeDate: '',
    typeTabs: [
      { label: '全部', value: '' },
      { label: '团课', value: '1' },
      { label: '私教', value: '2' },
    ],
    activeType: '',
    list: [] as CourseCard[],
    loaded: false,
    loadError: false,
    // 请求序号：快速切日期/类型时丢弃旧请求结果，避免列表串数据
    requestId: 0,
  },

  onLoad() {
    const dates = buildDates()
    // 晚上 20 点后当天课程基本结束，默认选中明天，避免一打开看到的都是已结束场次
    const defaultIndex = new Date().getHours() >= 20 ? 1 : 0
    this.setData({ dates, activeDate: dates[defaultIndex].value })
  },

  // 从预约页返回时也要刷新，名额和已预约标记可能都变了
  onShow() {
    if (this.data.activeDate) {
      this.loadList()
    }
  },

  onPullDownRefresh() {
    this.loadList().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  handleSwitchDate(e: TapEvent) {
    const value = e.currentTarget.dataset.value as string
    if (value === this.data.activeDate) {
      return
    }
    this.setData({ activeDate: value, list: [], loaded: false, loadError: false })
    this.loadList()
  },

  handleSwitchType(e: TapEvent) {
    const value = e.currentTarget.dataset.value as string
    if (value === this.data.activeType) {
      return
    }
    this.setData({ activeType: value, list: [], loaded: false, loadError: false })
    this.loadList()
  },

  handleRetry() {
    this.setData({ loaded: false, loadError: false })
    this.loadList()
  },

  async loadList() {
    const requestId = this.data.requestId + 1
    this.setData({ requestId, loadError: false })
    try {
      const params: Record<string, string> = { date: this.data.activeDate }
      if (this.data.activeType) {
        params.type = this.data.activeType
      }
      const list = await request<CourseScheduleItem[]>({
        url: '/api/app/courses',
        data: params,
        loading: true,
        showError: false,
      })
      if (requestId !== this.data.requestId) {
        return
      }
      const bookedIds = await this.loadBookedIds()
      if (requestId !== this.data.requestId) {
        return
      }
      this.setData({ list: list.map((item) => toCard(item, bookedIds)), loaded: true })
    } catch (err) {
      if (requestId !== this.data.requestId) {
        return
      }
      console.warn('加载课程排期失败', err)
      this.setData({ list: [], loaded: true, loadError: true })
    }
  },

  /** 当前会员当天已预约的排期，未登录不查询，浏览课程不需要登录 */
  async loadBookedIds(): Promise<number[]> {
    if (!getToken()) {
      return []
    }
    try {
      return await request<number[]>({
        url: '/api/app/booking/booked',
        data: { date: this.data.activeDate },
        showError: false,
      })
    } catch (err) {
      return []
    }
  },

  async handleTapCourse(e: TapEvent) {
    const scheduleId = e.currentTarget.dataset.id as number
    const card = this.data.list.find((item) => item.scheduleId === scheduleId)
    if (!card) {
      return
    }
    if (card.booked) {
      wx.showToast({ title: '该场次已预约', icon: 'none' })
      return
    }
    if (card.status !== 0 || card.remain <= 0) {
      wx.showToast({ title: card.statusText, icon: 'none' })
      return
    }
    // 排期谁都能看，但选课预约必须先有有效会员卡
    const ok = await ensureMember('预约课程')
    if (!ok) {
      return
    }
    const confirmed = await confirmBooking(card)
    if (!confirmed) {
      return
    }
    try {
      await request({
        url: '/api/app/booking',
        method: 'POST',
        data: { scheduleId },
        loading: true,
        loadingText: '预约中...',
      })
      wx.showToast({ title: '预约成功', icon: 'success' })
      this.loadList()
    } catch (err) {
      // request 层已统一 toast，这里不重复提示
    }
  },
})
