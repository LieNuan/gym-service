// pages/ai/ai.ts
import { request } from '../../utils/request'

interface ChatMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
}

interface AiChatResult {
  reply: string
}

// 已存在的消息 id：1 是欢迎语，新消息从 2 开始递增
let nextMessageId = 2

Page({
  data: {
    messages: [
      {
        id: 1,
        role: 'assistant',
        content: '你好，我是 24hFitness 智能助手。关于健身、课程或会员卡有任何问题，都可以直接问我。',
      },
    ] as ChatMessage[],
    inputValue: '',
    sending: false,
    scrollTo: 'msg-1',
  },

  handleInput(e: WechatMiniprogram.Input) {
    this.setData({ inputValue: e.detail.value })
  },

  async handleSend() {
    if (this.data.sending) {
      return
    }
    const text = this.data.inputValue.trim()
    if (!text) {
      wx.showToast({ title: '请输入消息内容', icon: 'none' })
      return
    }
    const userMessage: ChatMessage = {
      id: nextMessageId++,
      role: 'user',
      content: text,
    }
    this.setData({
      messages: this.data.messages.concat(userMessage),
      inputValue: '',
      sending: true,
      scrollTo: 'msg-thinking',
    })
    try {
      // AI 回复较慢，单独把超时调到 60 秒，避免默认 10 秒超时误报
      const result = await request<AiChatResult>({
        url: '/api/app/ai/chat',
        method: 'POST',
        data: { message: text },
        timeout: 60000,
        showError: false,
      })
      const assistantMessage: ChatMessage = {
        id: nextMessageId++,
        role: 'assistant',
        content: (result && result.reply) || '抱歉，我暂时没有想好怎么回答，换个问法试试？',
      }
      this.setData({
        messages: this.data.messages.concat(assistantMessage),
        sending: false,
        scrollTo: `msg-${assistantMessage.id}`,
      })
    } catch (err) {
      this.setData({ sending: false })
      const message = (err as Error).message || 'AI 助手暂时无法回复，请稍后重试'
      wx.showToast({ title: message, icon: 'none' })
    }
  },
})
