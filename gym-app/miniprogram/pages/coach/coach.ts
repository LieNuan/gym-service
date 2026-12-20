// pages/coach/coach.ts
import { request } from '../../utils/request'

/** 与后端 AppCoachVO 对齐 */
interface CoachItem {
  id: number
  name: string
  avatarUrl: string
  gender: number
  title: string
  specialty: string
  intro: string
  teachYears: number
}

/** 页面展示用，预先算好首字头像、性别、从业年限等文案 */
interface CoachCard extends CoachItem {
  initial: string
  genderText: string
  yearsText: string
  specialtyText: string
  introText: string
}

interface InputEvent {
  detail: {
    value: string
  }
}

const GENDER_TEXT: Record<number, string> = {
  1: '男',
  2: '女',
}

const toCard = (item: CoachItem): CoachCard => {
  return {
    ...item,
    initial: item.name ? item.name.slice(0, 1) : '教',
    genderText: GENDER_TEXT[item.gender] || '',
    yearsText: item.teachYears && item.teachYears > 0 ? `从业 ${item.teachYears} 年` : '新晋教练',
    specialtyText: item.specialty || '暂无擅长方向',
    introText: item.intro || '这位教练还没有填写个人简介。',
  }
}

/** 按姓名、头衔、擅长方向、简介做本地模糊过滤 */
const filterCoaches = (all: CoachCard[], keyword: string): CoachCard[] => {
  const key = keyword.trim().toLowerCase()
  if (!key) {
    return all
  }
  return all.filter((item) => {
    const text = `${item.name} ${item.title} ${item.specialty} ${item.intro}`.toLowerCase()
    return text.indexOf(key) >= 0
  })
}

Page({
  data: {
    keyword: '',
    all: [] as CoachCard[],
    list: [] as CoachCard[],
    loading: false,
    loaded: false,
  },

  onLoad() {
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
      const list = await request<CoachItem[]>({
        url: '/api/app/coach',
        showError: false,
      })
      const all = list.map(toCard)
      this.setData({
        all,
        list: filterCoaches(all, this.data.keyword),
        loaded: true,
      })
    } catch (err) {
      wx.showToast({ title: (err as Error).message || '加载教练失败', icon: 'none' })
      this.setData({ loaded: true })
    } finally {
      this.setData({ loading: false })
    }
  },

  handleKeywordInput(e: InputEvent) {
    const keyword = e.detail.value
    this.setData({
      keyword,
      list: filterCoaches(this.data.all, keyword),
    })
  },

  clearKeyword() {
    this.setData({ keyword: '', list: this.data.all })
  },
})
