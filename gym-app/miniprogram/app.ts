// app.ts
import { login } from './utils/auth'
import { getMember } from './utils/storage'

App<IAppOption>({
  globalData: {
    memberId: null,
    nickname: '',
    avatarUrl: '',
  },
  onLaunch() {
    const member = getMember()
    if (member) {
      this.globalData.memberId = member.memberId
      this.globalData.nickname = member.nickname
      this.globalData.avatarUrl = member.avatarUrl
    }

    // 静默登录：失败不阻塞小程序启动，后续请求遇到登录失效会自动重新登录
    login()
      .then((data) => {
        // 登录返回的昵称/头像同步到全局，首页等处可直接展示
        this.globalData.memberId = data.memberId
        this.globalData.nickname = data.nickname || this.globalData.nickname
        this.globalData.avatarUrl = data.avatarUrl || this.globalData.avatarUrl
      })
      .catch((err: Error) => {
        console.warn('启动登录失败', err.message)
      })
  },
})
