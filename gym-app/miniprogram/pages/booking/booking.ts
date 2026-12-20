// pages/booking/booking.ts
import { request } from '../../utils/request'
import { parseDateTime, formatDay, formatClock, formatShortDateTime } from '../../utils/util'

/** 与后端 BookingVO 对齐 */
interface BookingItem {
  bookingId: number
  scheduleId: number
  courseId: number
  courseType: number
  courseTypeName: string
  courseName: string
  coachName: string
  startTime: string
  endTime: string
  room: string
  status: number
  statusName: string
  cancelTime: string
  cancelReason: string
  createdAt: string
}

/** 页面展示用，额外算好时间文案和能否取消 */
interface BookingCard extends BookingItem {
  dateText: string
  timeText: string
  createdText: string
  roomText: string
  cancelInfoText: string
  statusText: string
  statusType: 'booked' | 'checked' | 'cancelled' | 'noshow'
  canCancel: boolean
}

interface PageData<T> {
  records: T[]
  current: number
  pageSize: number
  total: number
  pages: number
}

interface TapEvent {
  currentTarget: {
    dataset: Record<string, any>
  }
}

const TABS = [
  { label: '全部', value: '' },
  { label: '已预约', value: '0' },
  { label: '已签到', value: '2' },
  { label: '已取消', value: '1' },
  { label: '爽约', value: '3' },
]

/** 预约状态样式：0已预约 1已取消 2已签到 3爽约 */
const STATUS_TYPE: Record<number, BookingCard['statusType']> = {
  0: 'booked',
  1: 'cancelled',
  2: 'checked',
  3: 'noshow',
}

const toCard = (item: BookingItem): BookingCard => {
  const end = parseDateTime(item.endTime)
  const ended = item.status === 0 && !!end && end.getTime() <= Date.now()
  let statusText = item.statusName
  let statusType: BookingCard['statusType'] = STATUS_TYPE[item.status] || 'cancelled'
  if (ended) {
    statusText = '已结束'
    statusType = 'cancelled'
  }
  const cancelInfoText =
    item.status === 1
      ? `取消于 ${formatShortDateTime(item.cancelTime)}${item.cancelReason ? ' · ' + item.cancelReason : ''}`
      : ''
  return {
    ...item,
    dateText: formatDay(item.startTime),
    timeText: `${formatClock(item.startTime)} - ${formatClock(item.endTime)}`,
    createdText: formatShortDateTime(item.createdAt),
    roomText: item.room || '待定',
    cancelInfoText,
    statusText,
    statusType,
    canCancel: item.status === 0 && !!end && end.getTime() > Date.now(),
  }
}

Page({
  data: {
    tabs: TABS,
    activeStatus: '',
    list: [] as BookingCard[],
    page: 1,
    pageSize: 10,
    total: 0,
    hasMore: true,
    loading: false,
    loaded: false,
    // 请求序号：快速切 tab 时丢弃旧请求的返回，避免列表串数据
    requestId: 0,
  },

  onShow() {
    this.reload()
  },

  onPullDownRefresh() {
    this.reload().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  onReachBottom() {
    if (this.data.hasMore && !this.data.loading) {
      this.loadList()
    }
  },

  handleSwitchTab(e: TapEvent) {
    const value = e.currentTarget.dataset.value as string
    if (value === this.data.activeStatus) {
      return
    }
    this.setData({ activeStatus: value })
    this.reload()
  },

  reload() {
    this.setData({ list: [], page: 1, total: 0, hasMore: true, loaded: false, loading: false })
    return this.loadList()
  },

  async loadList() {
    if (this.data.loading) {
      return
    }
    const requestId = this.data.requestId + 1
    this.setData({ loading: true, requestId })
    try {
      const params: Record<string, any> = { page: this.data.page, pageSize: this.data.pageSize }
      if (this.data.activeStatus) {
        params.status = this.data.activeStatus
      }
      const result = await request<PageData<BookingItem>>({
        url: '/api/app/booking',
        data: params,
        showError: false,
      })
      if (requestId !== this.data.requestId) {
        return
      }
      const cards = result.records.map(toCard)
      const list = this.data.page === 1 ? cards : this.data.list.concat(cards)
      this.setData({
        list,
        page: this.data.page + 1,
        total: result.total,
        hasMore: list.length < result.total,
        loaded: true,
      })
    } catch (err) {
      if (requestId !== this.data.requestId) {
        return
      }
      wx.showToast({ title: (err as Error).message || '加载预约失败', icon: 'none' })
      this.setData({ loaded: true })
    } finally {
      if (requestId === this.data.requestId) {
        this.setData({ loading: false })
      }
    }
  },

  handleCancel(e: TapEvent) {
    const bookingId = e.currentTarget.dataset.id as number
    const card = this.data.list.find((item) => item.bookingId === bookingId)
    if (!card || !card.canCancel) {
      return
    }
    wx.showModal({
      title: '取消预约',
      content: `确定取消「${card.courseName}」吗？名额会立即退回。`,
      confirmText: '取消预约',
      confirmColor: '#dc2626',
      success: (res) => {
        if (!res.confirm) {
          return
        }
        this.doCancel(bookingId)
      },
    })
  },

  async doCancel(bookingId: number) {
    try {
      await request({
        url: `/api/app/booking/${bookingId}/cancel`,
        method: 'POST',
        data: { cancelReason: '会员主动取消' },
        loading: true,
        loadingText: '取消中...',
      })
      wx.showToast({ title: '已取消预约', icon: 'success' })
      this.reload()
    } catch (err) {
      // request 层已统一 toast，这里不重复提示
    }
  },

  goCourse() {
    wx.switchTab({ url: '/pages/course/course' })
  },
})
