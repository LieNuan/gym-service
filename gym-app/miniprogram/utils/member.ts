/**
 * 会员状态：非会员可以浏览，操作类功能（选教练、预约课程）前调用 ensureMember 拦截
 */
import { request } from './request'

/** 与后端 MemberVO 对齐的展示字段 */
export interface MemberProfile {
  id: number
  memberNo: string
  nickname: string
  avatarUrl: string
  mobile: string
  gender: number
  height: number | null
  targetWeight: number | null
  memberType: number
  memberTypeName: string
  cardExpireDate: string
  remainDays: number
  status: number
  statusName: string
}

let cached: MemberProfile | null = null

/** 拉取会员信息，force=true 强制刷新 */
export const loadProfile = async (force = false): Promise<MemberProfile> => {
  if (cached && !force) {
    return cached
  }
  const profile = await request<MemberProfile>({
    url: '/api/app/member/profile',
    showError: false,
  })
  cached = profile
  return profile
}

/** 本地缓存中的会员信息（未请求过返回 null） */
export const getCachedProfile = (): MemberProfile | null => {
  return cached
}

/** 绑定手机号、退出登录后要清缓存，避免还在用旧的会员状态 */
export const clearProfileCache = () => {
  cached = null
}

/** 是否为有效期内的会员 */
export const isActiveMember = (profile: MemberProfile | null): boolean => {
  return !!profile && profile.memberType > 0 && profile.remainDays > 0
}

/** 性别文案 */
export const genderTextOf = (gender?: number | null): string => {
  if (gender === 1) {
    return '男'
  }
  if (gender === 2) {
    return '女'
  }
  return '未设置'
}

/** 卡种，与后端 MemberTypeEnum 对齐 */
export interface CardType {
  value: number
  label: string
  duration: string
  desc: string
}

export const CARD_TYPES: CardType[] = [
  { value: 1, label: '月卡', duration: '1 个月', desc: '体验尝鲜，随时开练' },
  { value: 2, label: '季卡', duration: '3 个月', desc: '坚持一季，养成习惯' },
  { value: 3, label: '年卡', duration: '12 个月', desc: '全年畅练，性价比之选' },
]

/** 在线开卡（模拟支付），成功后返回最新会员信息 */
export const openCard = async (memberType: number): Promise<MemberProfile> => {
  const profile = await request<MemberProfile>({
    url: '/api/app/member/open-card',
    method: 'POST',
    data: { memberType },
    loading: true,
    loadingText: '开通中...',
  })
  cached = profile
  return profile
}

/** 编辑个人资料，传了的字段才更新 */
export const updateProfile = async (data: Record<string, any>): Promise<MemberProfile> => {
  const profile = await request<MemberProfile>({
    url: '/api/app/member/profile',
    method: 'PUT',
    data,
    loading: true,
    loadingText: '保存中...',
  })
  cached = profile
  return profile
}

/** 非会员引导开卡的弹窗，确认返回 true */
const confirmOpenCard = (title: string, content: string): Promise<boolean> => {
  return new Promise((resolve) => {
    wx.showModal({
      title,
      content,
      confirmText: '去开通',
      cancelText: '再看看',
      success: (res) => resolve(!!res.confirm),
      fail: () => resolve(false),
    })
  })
}

/**
 * 操作前置校验：非会员和已过期会员都给出对应提示并返回 false
 *
 * @param action 操作名，如「选教练」「预约课程」
 */
export const ensureMember = async (action: string): Promise<boolean> => {
  let profile: MemberProfile
  try {
    profile = await loadProfile(true)
  } catch (err) {
    wx.showToast({ title: (err as Error).message || '获取会员信息失败', icon: 'none' })
    return false
  }
  if (profile.memberType <= 0) {
    const go = await confirmOpenCard('还不是会员', `开通会员后才能${action}，现在去开通？`)
    if (go) {
      wx.switchTab({ url: '/pages/mine/mine' })
    }
    return false
  }
  if (profile.remainDays <= 0) {
    const go = await confirmOpenCard('会员卡已到期', `续费后才能${action}，现在去续费？`)
    if (go) {
      wx.switchTab({ url: '/pages/mine/mine' })
    }
    return false
  }
  return true
}
