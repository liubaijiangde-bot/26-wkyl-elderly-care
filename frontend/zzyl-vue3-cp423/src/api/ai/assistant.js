import request from '@/utils/request'

// 发送AI聊天消息
export function sendChatMessage(data) {
  return request({
    url: '/ai/assistant/chat',
    method: 'post',
    data: data
  })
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
