// pages/profile/profile.ts
import { request } from '../../utils/request'
import { MemberProfile, updateProfile, genderTextOf } from '../../utils/member'

interface InputEvent {
  detail: {
    value: string
  }
}

interface TapEvent {
  currentTarget: {
    dataset: Record<string, any>
  }
}

const toNumber = (value: string): number | null => {
  const trimmed = value.trim()
  if (!trimmed) {
    return null
  }
  const num = Number(trimmed)
  return isNaN(num) ? null : num
}

Page({
  data: {
    loading: false,
    saving: false,
    nickname: '',
    gender: 0,
    genderText: '未设置',
    heightInput: '',
    targetWeightInput: '',
    mobile: '',
    memberNo: '',
    genderOptions: [
      { value: 0, label: '保密' },
      { value: 1, label: '男' },
      { value: 2, label: '女' },
    ],
  },

  onLoad() {
    this.loadProfile()
  },

  async loadProfile() {
    this.setData({ loading: true })
    try {
      const profile = await request<MemberProfile>({
        url: '/api/app/member/profile',
        showError: false,
      })
      this.applyProfile(profile)
    } catch (err) {
      wx.showToast({ title: (err as Error).message || '获取个人资料失败', icon: 'none' })
    } finally {
      this.setData({ loading: false })
    }
  },

  applyProfile(profile: MemberProfile) {
    this.setData({
      nickname: profile.nickname || '',
      gender: profile.gender || 0,
      genderText: genderTextOf(profile.gender),
      heightInput: profile.height != null ? `${profile.height}` : '',
      targetWeightInput: profile.targetWeight != null ? `${profile.targetWeight}` : '',
      mobile: profile.mobile || '',
      memberNo: profile.memberNo || '',
    })
  },

  handleNicknameInput(e: InputEvent) {
    this.setData({ nickname: e.detail.value })
  },

  handleHeightInput(e: InputEvent) {
    this.setData({ heightInput: e.detail.value })
  },

  handleTargetWeightInput(e: InputEvent) {
    this.setData({ targetWeightInput: e.detail.value })
  },

  handleSelectGender(e: TapEvent) {
    const value = Number(e.currentTarget.dataset.value)
    this.setData({
      gender: value,
      genderText: genderTextOf(value),
    })
  },

  async handleSave() {
    if (this.data.saving) {
      return
    }
    const nickname = this.data.nickname.trim()
    if (!nickname) {
      wx.showToast({ title: '请输入昵称', icon: 'none' })
      return
    }
    if (nickname.length > 64) {
      wx.showToast({ title: '昵称不能超过 64 个字符', icon: 'none' })
      return
    }

    const payload: Record<string, any> = {
      nickname,
      gender: this.data.gender,
    }

    const heightText = this.data.heightInput.trim()
    if (heightText) {
      const height = toNumber(heightText)
      if (height === null) {
        wx.showToast({ title: '身高请填写数字', icon: 'none' })
        return
      }
      if (height < 50 || height > 300) {
        wx.showToast({ title: '身高需在 50 ~ 300cm 之间', icon: 'none' })
        return
      }
      payload.height = height
    }

    const weightText = this.data.targetWeightInput.trim()
    if (weightText) {
      const targetWeight = toNumber(weightText)
      if (targetWeight === null) {
        wx.showToast({ title: '目标体重请填写数字', icon: 'none' })
        return
      }
      if (targetWeight < 20 || targetWeight > 500) {
        wx.showToast({ title: '目标体重需在 20 ~ 500kg 之间', icon: 'none' })
        return
      }
      payload.targetWeight = targetWeight
    }

    this.setData({ saving: true })
    try {
      const profile = await updateProfile(payload)
      const app = getApp<IAppOption>()
      app.globalData.nickname = profile.nickname || nickname
      app.globalData.avatarUrl = profile.avatarUrl || app.globalData.avatarUrl
      wx.showToast({ title: '保存成功', icon: 'success' })
      setTimeout(() => {
        wx.navigateBack()
      }, 600)
    } catch (err) {
      // request 层已统一 toast，这里不重复提示
    } finally {
      this.setData({ saving: false })
    }
  },
})
