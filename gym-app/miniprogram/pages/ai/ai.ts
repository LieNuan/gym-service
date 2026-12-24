// pages/ai/ai.ts
import { request, streamRequest } from '../../utils/request'
import type { StreamHandle } from '../../utils/request'
import { getAiSessionId, saveAiSessionId } from '../../utils/storage'

interface ChatMessage {
  id: number
  role: 'user' | 'assistant'
  content: string
}

interface AiMessageItem {
  id: number
  role: 'user' | 'assistant'
  content: string
  createdAt: string
}

// 已存在的消息 id：1 是欢迎语，新消息从 2 开始递增
let nextMessageId = 2

// 当前进行中的流式请求与渲染定时器，页面卸载时需要清理
let activeStream: StreamHandle | null = null
let cancelStreamRender: (() => void) | null = null

// 生成会话 ID：只含字母、数字、下划线，符合后端 sessionId 格式校验
const createSessionId = () => {
  const random = Math.random().toString(36).slice(2, 10)
  return `s_${Date.now()}_${random}`
}

const welcomeMessage = (): ChatMessage => ({
  id: 1,
  role: 'assistant',
  content: '你好，我是 24hFitness 智能助手。关于健身、课程或会员卡有任何问题，都可以直接问我。',
})

Page({
  data: {
    messages: [welcomeMessage()] as ChatMessage[],
    inputValue: '',
    sending: false,
    scrollTo: 'msg-1',
    sessionId: '',
  },

  onShow() {
    if (this.data.sending) {
      return
    }
    this.syncSession()
  },

  /** 读取当前会话 ID，并从后端拉取该会话的历史消息 */
  async syncSession() {
    const saved = getAiSessionId()
    const sessionId = saved || createSessionId()
    if (!saved) {
      saveAiSessionId(sessionId)
    }
    this.setData({ sessionId })
    try {
      const list = await request<AiMessageItem[]>({
        url: `/api/app/ai/sessions/${encodeURIComponent(sessionId)}/messages`,
        showError: false,
      })
      // 请求返回时如果会话已切换，丢弃旧结果
      if (this.data.sessionId !== sessionId) {
        return
      }
      const messages: ChatMessage[] = [welcomeMessage()]
      let messageId = 2
      ;(list || []).forEach((item) => {
        messages.push({
          id: messageId++,
          role: item.role === 'user' ? 'user' : 'assistant',
          content: item.content,
        })
      })
      nextMessageId = messageId
      const lastId = messages[messages.length - 1].id
      this.setData({
        messages,
        scrollTo: `msg-${lastId}`,
      })
    } catch (err) {
      // 未登录或网络异常时保留当前页面内容，不影响继续输入
    }
  },

  handleInput(e: WechatMiniprogram.Input) {
    this.setData({ inputValue: e.detail.value })
  },

  openHistory() {
    if (this.data.sending) {
      return
    }
    wx.navigateTo({ url: '/pages/ai-history/ai-history' })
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
    const assistantId = nextMessageId++
    const assistantMessage: ChatMessage = {
      id: assistantId,
      role: 'assistant',
      content: '',
    }
    this.setData({
      messages: this.data.messages.concat(userMessage, assistantMessage),
      inputValue: '',
      sending: true,
      scrollTo: `msg-${assistantId}`,
    })

    let content = ''
    let lastRender = 0
    let renderTimer: ReturnType<typeof setTimeout> | null = null

    const flush = () => {
      if (renderTimer) {
        clearTimeout(renderTimer)
        renderTimer = null
      }
      const index = this.data.messages.findIndex((item) => item.id === assistantId)
      if (index < 0) {
        return
      }
      const messages = this.data.messages.slice()
      messages[index] = { ...messages[index], content }
      this.setData({ messages, scrollTo: `msg-${assistantId}` })
    }

    // 按 80ms 节流刷新，避免每个 token 都 setData 导致页面卡顿
    const scheduleFlush = () => {
      const now = Date.now()
      if (now - lastRender >= 80) {
        lastRender = now
        flush()
        return
      }
      if (!renderTimer) {
        renderTimer = setTimeout(() => {
          lastRender = Date.now()
          flush()
        }, 80)
      }
    }

    cancelStreamRender = () => {
      if (renderTimer) {
        clearTimeout(renderTimer)
        renderTimer = null
      }
    }

    activeStream = streamRequest({
      url: '/api/app/ai/chat/stream',
      method: 'POST',
      data: { message: text, sessionId: this.data.sessionId },
      timeout: 60000,
      onMessage: (chunk) => {
        content += chunk
        scheduleFlush()
      },
      onDone: () => {
        activeStream = null
        cancelStreamRender = null
        if (!content) {
          content = '抱歉，我暂时没有想好怎么回答，换个问法试试？'
        }
        flush()
        this.setData({ sending: false })
      },
      onError: (message) => {
        activeStream = null
        cancelStreamRender = null
        if (renderTimer) {
          clearTimeout(renderTimer)
          renderTimer = null
        }
        if (!content) {
          // 没生成任何内容就失败，移除占位气泡
          const messages = this.data.messages.filter((item) => item.id !== assistantId)
          this.setData({ messages, sending: false })
        } else {
          // 已生成部分内容则保留在页面上
          flush()
          this.setData({ sending: false })
        }
        wx.showToast({ title: message || 'AI 助手暂时无法回复，请稍后重试', icon: 'none' })
      },
    })
  },

  onUnload() {
    if (cancelStreamRender) {
      cancelStreamRender()
      cancelStreamRender = null
    }
    if (activeStream) {
      activeStream.abort()
      activeStream = null
    }
  },

  handleNewChat() {
    if (this.data.sending) {
      return
    }
    // 新建会话只切换 sessionId，旧会话保留在历史记录中
    const sessionId = createSessionId()
    saveAiSessionId(sessionId)
    nextMessageId = 2
    this.setData({
      sessionId,
      messages: [welcomeMessage()],
      inputValue: '',
      sending: false,
      scrollTo: 'msg-1',
    })
  },
})
