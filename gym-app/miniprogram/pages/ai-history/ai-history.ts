// pages/ai-history/ai-history.ts
import { request } from '../../utils/request'
import { getAiSessionId, saveAiSessionId } from '../../utils/storage'
import { formatShortDateTime } from '../../utils/util'

interface AiSessionItem {
  sessionId: string
  title: string
  updatedAt: string
}

interface SessionCard extends AiSessionItem {
  timeText: string
  active: boolean
}

interface TapEvent {
  currentTarget: {
    dataset: Record<string, any>
  }
}

Page({
  data: {
    list: [] as SessionCard[],
    loading: false,
    loaded: false,
  },

  onShow() {
    this.loadList()
  },

  onPullDownRefresh() {
    this.loadList().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadList() {
    if (this.data.loading) {
      return
    }
    this.setData({ loading: true })
    try {
      const list = await request<AiSessionItem[]>({
        url: '/api/app/ai/sessions',
        showError: false,
      })
      const current = getAiSessionId()
      this.setData({
        list: (list || []).map((item) => ({
          ...item,
          timeText: formatShortDateTime(item.updatedAt),
          active: item.sessionId === current,
        })),
        loaded: true,
      })
    } catch (err) {
      wx.showToast({ title: (err as Error).message || '加载历史会话失败', icon: 'none' })
      this.setData({ loaded: true })
    } finally {
      this.setData({ loading: false })
    }
  },

  handleSelect(e: TapEvent) {
    const sessionId = e.currentTarget.dataset.sessionId as string
    if (!sessionId) {
      return
    }
    saveAiSessionId(sessionId)
    wx.navigateBack()
  },
})
