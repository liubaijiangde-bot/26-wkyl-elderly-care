import request from '@/utils/request'
import { getToken } from '@/utils/auth'

// 发送AI聊天消息（非流式）
export function sendChatMessage(data) {
  return request({
    url: '/ai/assistant/chat',
    method: 'post',
    data: data
  })
}

// 发送AI聊天消息（SSE 流式，打字机效果）
// handlers: { delta(content), status(text), error(message), done() }
// 返回 { task, abort }，abort 可中断请求
export function sendChatMessageStream(data, handlers = {}) {
  const controller = new AbortController()
  const base = import.meta.env.VITE_APP_BASE_API || ''
  const task = (async () => {
    const resp = await fetch(base + '/ai/assistant/chat/stream', {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
        'Authorization': 'Bearer ' + getToken()
      },
      body: JSON.stringify(data),
      signal: controller.signal
    })
    if (!resp.ok || !resp.body) throw new Error('SSE http status ' + resp.status)
    const reader = resp.body.getReader()
    const decoder = new TextDecoder('utf-8')
    let buffer = ''
    const handleEvent = (payload) => {
      if (!payload || typeof payload.type !== 'string') return
      const fn = handlers[payload.type]
      if (typeof fn === 'function') fn(payload.content || '')
    }
    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      buffer += decoder.decode(value, { stream: true })
      // 按 SSE 空行分割事件块
      let idx
      while ((idx = buffer.indexOf('\n\n')) !== -1) {
        const block = buffer.slice(0, idx)
        buffer = buffer.slice(idx + 2)
        const dataLine = block.split('\n').find(l => l.startsWith('data:'))
        if (!dataLine) continue
        try { handleEvent(JSON.parse(dataLine.slice(5).trim())) } catch (_) {}
      }
    }
    if (typeof handlers.done === 'function') handlers.done()
  })()
  return { task, abort: () => controller.abort() }
}

// 获取会话历史
export function getChatHistory(sessionId) {
  return request({
    url: '/ai/assistant/history/' + sessionId,
    method: 'get'
  })
}

// 创建新会话
export function createSession() {
  return request({
    url: '/ai/assistant/session',
    method: 'post'
  })
}