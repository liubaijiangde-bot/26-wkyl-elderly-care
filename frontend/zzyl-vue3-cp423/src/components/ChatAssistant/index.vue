<template>
  <div class="zhongzhou-ai-assistant">
    <!-- 浮动按钮 -->
    <div class="assistant-btn" @click="toggleChat" :class="{ 'is-active': visible }" :style="btnStyle">
      <div class="assistant-btn-inner">
        <svg-icon v-if="!visible" icon-class="ai" style="font-size: 24px; color: #fff" />
        <el-icon v-else :size="22" color="#fff"><Close /></el-icon>
      </div>
      <div class="assistant-btn-label" v-if="!visible">AI助手</div>
    </div>

    <!-- 聊天弹窗 -->
    <transition name="chat-fade">
      <div v-if="visible" class="assistant-chat-window" :style="windowStyle">
        <!-- 头部 -->
        <div class="chat-header">
          <div class="chat-header-left">
            <svg-icon icon-class="ai" style="font-size: 20px; margin-right: 8px" />
            <span>中州养老助手</span>
          </div>
          <div class="chat-header-actions">
            <el-tooltip content="清空对话" placement="bottom">
              <el-icon class="action-icon" @click="clearMessages"><Delete /></el-icon>
            </el-tooltip>
            <el-tooltip content="最小化" placement="bottom">
              <el-icon class="action-icon" @click="visible = false"><Minus /></el-icon>
            </el-tooltip>
          </div>
        </div>

        <!-- 消息列表 -->
        <div class="chat-body" ref="chatBodyRef" @scroll="onScroll">
          <div v-if="!messages.length" class="chat-empty">
            <svg-icon icon-class="ai" style="font-size: 48px; color: #ddd; margin-bottom: 12px" />
            <p>您好！我是中州养老助手</p>
            <p class="empty-hint">有任何问题都可以随时向我咨询～</p>
          </div>
          <div v-for="(msg, index) in messages" :key="index" class="message-row" :class="msg.role">
            <div class="message-avatar">
              <svg-icon v-if="msg.role === 'assistant'" icon-class="ai" style="font-size: 18px" />
              <el-avatar v-else :size="32" :src="userAvatar || undefined" icon="UserFilled" />
            </div>
            <div class="message-bubble" v-html="msg.content"></div>
          </div>
          <!-- 加载状态 -->
          <div v-if="loading" class="message-row assistant">
            <div class="message-avatar">
              <svg-icon icon-class="ai" style="font-size: 18px" />
            </div>
            <div class="message-bubble loading-bubble">
              <span class="dot-pulse"></span>
            </div>
          </div>
        </div>

        <!-- 底部输入 -->
        <div class="chat-footer">
          <el-input
            v-model="inputText"
            type="textarea"
            :rows="2"
            placeholder="请输入您的问题..."
            :disabled="loading"
            @keydown.enter.exact.prevent="sendMessage"
            resize="none"
          />
          <div class="chat-footer-actions">
            <span class="footer-tip">按 Enter 发送</span>
            <el-button type="primary" :loading="loading" @click="sendMessage" :disabled="!inputText.trim()">
              发送
            </el-button>
          </div>
        </div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, nextTick, watch, onMounted } from 'vue'
import { Delete, Minus, Close } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { sendChatMessage, createSession } from '@/api/ai/assistant'
import useUserStore from '@/store/modules/user'

const visible = ref(false)
const loading = ref(false)
const inputText = ref('')
const messages = ref([])
const sessionId = ref('')
const chatBodyRef = ref(null)
const dragPosition = ref({ x: 0, y: 0 })

const userStore = useUserStore()
const userAvatar = computed(() => userStore.avatar)

// 窗口位置样式
const btnStyle = computed(() => ({
  transform: `translate(${dragPosition.value.x}px, ${dragPosition.value.y}px)`
}))

const windowStyle = computed(() => ({
  transform: `translate(${dragPosition.value.x}px, ${dragPosition.value.y}px)`
}))

// 切换聊天窗口
function toggleChat() {
  if (!visible.value) {
    createNewSession()
  }
  visible.value = !visible.value
}

// 创建新会话
async function createNewSession() {
  try {
    const res = await createSession()
    sessionId.value = res.data || ''
  } catch (e) {
    // 静默失败，使用空session
    sessionId.value = ''
  }
}

// 发送消息
async function sendMessage() {
  const text = inputText.value.trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', content: text })
  inputText.value = ''
  loading.value = true
  scrollToBottom()

  try {
    const res = await sendChatMessage({
      sessionId: sessionId.value,
      message: text
    })
    const reply = res.data || res.msg || '抱歉，暂时无法回答该问题，请稍后再试。'
    messages.value.push({ role: 'assistant', content: reply })
  } catch (e) {
    messages.value.push({
      role: 'assistant',
      content: '抱歉，服务暂时不可用，请稍后再试。'
    })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

// 清空消息
function clearMessages() {
  messages.value = []
  createNewSession()
  ElMessage.success('已清空对话')
}

// 滚动到底部
function scrollToBottom() {
  nextTick(() => {
    if (chatBodyRef.value) {
      chatBodyRef.value.scrollTop = chatBodyRef.value.scrollHeight
    }
  })
}

function onScroll() {
  // 预留：可做滚动加载历史
}
</script>

<style lang="scss" scoped>
.zhongzhou-ai-assistant {
  position: fixed;
  z-index: 9999;
  bottom: 120px;
  right: 30px;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'Helvetica Neue', Arial, sans-serif;
}

/* 浮动按钮 */
.assistant-btn {
  position: absolute;
  right: 0;
  bottom: 0;
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 14px;
  background: linear-gradient(135deg, #409EFF, #3375b9);
  border-radius: 28px;
  cursor: pointer;
  box-shadow: 0 4px 16px rgba(64, 158, 255, 0.4);
  transition: all 0.3s ease;
  user-select: none;
  white-space: nowrap;

  &:hover {
    transform: scale(1.05);
    box-shadow: 0 6px 24px rgba(64, 158, 255, 0.5);
  }

  &.is-active {
    background: #e74c3c;
    padding: 10px;
    border-radius: 50%;
    box-shadow: 0 4px 16px rgba(231, 76, 60, 0.4);

    &:hover {
      background: #c0392b;
    }
  }

  .assistant-btn-inner {
    display: flex;
    align-items: center;
    justify-content: center;
  }

  .assistant-btn-label {
    color: #fff;
    font-size: 14px;
    font-weight: 500;
    letter-spacing: 1px;
  }
}

/* 聊天窗口 */
.assistant-chat-window {
  position: absolute;
  right: 0;
  bottom: 60px;
  width: 380px;
  height: 560px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

/* 头部 */
.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: linear-gradient(135deg, #409EFF, #3375b9);
  color: #fff;
  flex-shrink: 0;

  .chat-header-left {
    display: flex;
    align-items: center;
    font-size: 16px;
    font-weight: 600;
  }

  .chat-header-actions {
    display: flex;
    gap: 8px;

    .action-icon {
      cursor: pointer;
      font-size: 16px;
      opacity: 0.8;
      transition: opacity 0.2s;

      &:hover {
        opacity: 1;
      }
    }
  }
}

/* 消息列表 */
.chat-body {
  flex: 1;
  padding: 16px;
  overflow-y: auto;
  background: #f5f7fa;

  &::-webkit-scrollbar {
    width: 4px;
  }
  &::-webkit-scrollbar-thumb {
    background: #d0d5dd;
    border-radius: 4px;
  }
}

.chat-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  color: #999;

  p {
    margin: 4px 0;
    font-size: 14px;
  }

  .empty-hint {
    font-size: 12px;
    color: #bbb;
  }
}

.message-row {
  display: flex;
  gap: 10px;
  margin-bottom: 16px;

  &.user {
    flex-direction: row-reverse;

    .message-avatar {
      margin-left: 0;
      margin-right: 0;
    }

    .message-bubble {
      background: #409EFF;
      color: #fff;
      border-radius: 16px 4px 16px 16px;
    }
  }

  &.assistant {
    .message-bubble {
      background: #fff;
      color: #333;
      border-radius: 4px 16px 16px 16px;
      box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
    }
  }

  .message-avatar {
    width: 32px;
    height: 32px;
    border-radius: 50%;
    display: flex;
    align-items: center;
    justify-content: center;
    background: #e8f0fe;
    flex-shrink: 0;
  }

  .message-bubble {
    max-width: 75%;
    padding: 10px 14px;
    font-size: 14px;
    line-height: 1.6;
    word-break: break-word;
  }
}

.loading-bubble {
  display: flex;
  align-items: center;
  padding: 12px 18px !important;
}

.dot-pulse {
  display: inline-block;
  width: 8px;
  height: 8px;
  background: #409EFF;
  border-radius: 50%;
  animation: pulse 1.2s infinite;
  position: relative;

  &::before,
  &::after {
    content: '';
    position: absolute;
    width: 8px;
    height: 8px;
    background: #409EFF;
    border-radius: 50%;
    animation: pulse 1.2s infinite;
  }
  &::before {
    left: -14px;
    animation-delay: 0.2s;
  }
  &::after {
    left: 14px;
    animation-delay: 0.4s;
  }
}

@keyframes pulse {
  0%, 60%, 100% { opacity: 0.3; }
  30% { opacity: 1; }
}

/* 底部输入 */
.chat-footer {
  padding: 12px 16px;
  border-top: 1px solid #eee;
  background: #fff;
  flex-shrink: 0;

  .chat-footer-actions {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-top: 8px;

    .footer-tip {
      font-size: 12px;
      color: #bbb;
    }
  }
}

/* 过渡动画 */
.chat-fade-enter-active,
.chat-fade-leave-active {
  transition: all 0.3s ease;
}
.chat-fade-enter-from,
.chat-fade-leave-to {
  opacity: 0;
  transform: translateY(20px) scale(0.95);
}
</style>
