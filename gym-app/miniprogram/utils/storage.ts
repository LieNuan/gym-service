/** 登录态本地存储：token 与会员基础信息 */

export interface MemberInfo {
  memberId: number
  nickname: string
  avatarUrl: string
}

export interface LoginResult extends MemberInfo {
  token: string
}

const TOKEN_KEY = 'gym_token'
const MEMBER_KEY = 'gym_member'

export const getToken = (): string => {
  return (wx.getStorageSync(TOKEN_KEY) as string) || ''
}

export const getMember = (): MemberInfo | null => {
  return (wx.getStorageSync(MEMBER_KEY) as MemberInfo) || null
}

export const saveLoginState = (data: LoginResult) => {
  wx.setStorageSync(TOKEN_KEY, data.token)
  wx.setStorageSync(MEMBER_KEY, {
    memberId: data.memberId,
    nickname: data.nickname,
    avatarUrl: data.avatarUrl,
  } as MemberInfo)
}

export const clearLoginState = () => {
  wx.removeStorageSync(TOKEN_KEY)
  wx.removeStorageSync(MEMBER_KEY)
}
