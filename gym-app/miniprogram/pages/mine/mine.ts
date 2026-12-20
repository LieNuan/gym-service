// pages/mine/mine.ts
import { login, logout } from '../../utils/auth'
import { request } from '../../utils/request'
import { saveLoginState, LoginResult } from '../../utils/storage'
import {
  MemberProfile,
  CARD_TYPES,
  clearProfileCache,
  loadProfile as fetchProfile,
  openCard,
  genderTextOf,
} from '../../utils/member'

Page({
  data: {
    profile: null as MemberProfile | null,
    loading: false,
    mobileInput: '',
    binding: false,
    cardTypes: CARD_TYPES,
    selectedType: 1,
    opening: false,
    isActive: false,
    memberBadge: '非会员',
    genderText: '未设置',
    heightText: '--',
    targetWeightText: '--',
    mobileText: '未绑定',
    canOpenCard: false,
    openCardTitle: '开通会员',
    openCardDesc: '模拟支付，开通后即可预约课程、选择教练',
  },

  onShow() {
    this.loadProfile()
  },

  onPullDownRefresh() {
    this.loadProfile().finally(() => {
      wx.stopPullDownRefresh()
    })
  },

  async loadProfile() {
    this.setData({ loading: true })
    try {
      // 与首页共用同一份会员状态缓存，避免两边显示不一致
      const profile = await fetchProfile(true)
      this.applyProfile(profile)

      const app = getApp<IAppOption>()
      app.globalData.memberId = profile.id
      app.globalData.nickname = profile.nickname || app.globalData.nickname
      app.globalData.avatarUrl = profile.avatarUrl || app.globalData.avatarUrl
    } catch (err) {
      const message = (err as Error).message || '获取会员信息失败'
      wx.showToast({ title: message, icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  applyProfile(profile: MemberProfile | null) {
    if (!profile) {
      this.setData({
        profile: null,
        isActive: false,
        memberBadge: '未登录',
        genderText: '未设置',
        heightText: '--',
        targetWeightText: '--',
        mobileText: '未绑定',
        canOpenCard: false,
        openCardTitle: '开通会员',
        openCardDesc: '模拟支付，开通后即可预约课程、选择教练',
      })
      return
    }
    const isActive = profile.memberType > 0 && profile.remainDays > 0
    const canOpenCard =
      (profile.memberType <= 0 || profile.remainDays <= 0) &&
      profile.status !== 1 &&
      profile.status !== 3
    this.setData({
      profile,
      isActive,
      memberBadge: profile.memberTypeName || '非会员',
      genderText: genderTextOf(profile.gender),
      heightText: profile.height != null ? `${profile.height} cm` : '--',
      targetWeightText: profile.targetWeight != null ? `${profile.targetWeight} kg` : '--',
      mobileText: profile.mobile || '未绑定',
      canOpenCard,
      openCardTitle: profile.memberType <= 0 ? '开通会员' : '续费会员',
      openCardDesc:
        profile.memberType <= 0
          ? '模拟支付，开通后即可预约课程、选择教练'
          : '模拟支付，续费后会员卡有效期往后顺延',
    })
  },

  handleMobileInput(e: WechatMiniprogram.Input) {
    this.setData({ mobileInput: e.detail.value })
  },

  /** 绑定手机号：认领前台开卡时按手机号建的档案，回来后要换成本地新 token */
  async handleBindMobile() {
    const mobile = this.data.mobileInput.trim()
    if (!/^1[3-9]\d{9}$/.test(mobile)) {
      wx.showToast({ title: '请输入正确的手机号', icon: 'none' })
      return
    }
    this.setData({ binding: true })
    try {
      const data = await request<LoginResult>({
        url: '/api/app/member/bind-mobile',
        method: 'POST',
        data: { mobile },
        loading: true,
        loadingText: '绑定中...',
      })
      // 认领后会员 id 和 token 都换成档案的，旧 token 已失效
      saveLoginState(data)
      // 会员状态变了，清掉首页、课程页等地方缓存的旧状态
      clearProfileCache()
      const app = getApp<IAppOption>()
      app.globalData.memberId = data.memberId
      app.globalData.nickname = data.nickname || app.globalData.nickname
      this.setData({ mobileInput: '' })
      await this.loadProfile()
      wx.showToast({ title: '绑定成功', icon: 'success' })
    } catch (err) {
      // request 层已统一 toast，这里不重复提示
    } finally {
      this.setData({ binding: false })
    }
  },

  handleSelectType(e: WechatMiniprogram.TouchEvent) {
    const value = e.currentTarget.dataset.value as number
    this.setData({ selectedType: value })
  },

  /** 在线开卡：模拟支付，直接调后端开通 */
  async handleOpenCard() {
    const type = CARD_TYPES.find((item) => item.value === this.data.selectedType)
    this.setData({ opening: true })
    try {
      const profile = await openCard(this.data.selectedType)
      this.applyProfile(profile)
      wx.showToast({ title: `${type ? type.label : '会员卡'}开通成功`, icon: 'success' })
    } catch (err) {
      // request 层已统一 toast，这里不重复提示
    } finally {
      this.setData({ opening: false })
    }
  },

  goProfile() {
    wx.navigateTo({ url: '/pages/profile/profile' })
  },

  goCoach() {
    wx.navigateTo({ url: '/pages/coach/coach' })
  },

  goBooking() {
    wx.switchTab({ url: '/pages/booking/booking' })
  },

  goCourse() {
    wx.switchTab({ url: '/pages/course/course' })
  },

  handleReLogin() {
    login()
      .then(() => this.loadProfile())
      .catch((err: Error) => {
        wx.showToast({ title: err.message || '登录失败', icon: 'none' })
      })
  },

  handleLogout() {
    logout()
    clearProfileCache()
    const app = getApp<IAppOption>()
    app.globalData.memberId = null
    app.globalData.nickname = ''
    app.globalData.avatarUrl = ''
    this.applyProfile(null)
    wx.showToast({ title: '已退出登录', icon: 'none' })
  },
})
