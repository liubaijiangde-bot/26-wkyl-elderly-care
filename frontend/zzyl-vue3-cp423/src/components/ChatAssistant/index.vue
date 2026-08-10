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
        <!-- 内容区域（overflow:hidden确保圆角裁剪） -->
        <div class="chat-content">
          <!-- 头部 + 拖拽移动 -->
          <div class="chat-header" @mousedown="startHeaderDrag">
            <div class="chat-header-left">
              <el-tooltip content="历史记录" placement="bottom">
                <el-icon class="header-btn" @click.stop="showHistory = !showHistory"><List /></el-icon>
              </el-tooltip>
              <svg-icon icon-class="ai" style="font-size: 20px; margin-right: 8px" />
              <span>万科养老助手</span>
            </div>
            <div class="chat-header-actions">
              <el-tooltip content="新建对话" placement="bottom">
                <el-icon class="action-icon" @click="newConversation"><Plus /></el-icon>
              </el-tooltip>
              <el-tooltip content="清空对话" placement="bottom">
                <el-icon class="action-icon" @click="clearMessages"><Delete /></el-icon>
              </el-tooltip>
              <el-tooltip content="最小化" placement="bottom">
                <el-icon class="action-icon" @click="visible = false"><Minus /></el-icon>
              </el-tooltip>
            </div>
          </div>

          <!-- 主体 -->
          <div class="chat-main">
            <!-- 历史记录侧栏 -->
            <transition name="slide-left">
              <div v-if="showHistory" class="history-sidebar">
                <div class="history-header">
                  <span>历史对话</span>
                  <el-icon class="close-his" @click="showHistory = false"><Close /></el-icon>
                </div>
                <div class="history-list">
                  <div v-for="c in conversations" :key="c.id" class="history-item"
                       :class="{ active: c.id === currentConvId }"
                       @click="switchConversation(c.id)">
                    <span class="his-title">{{ c.title }}</span>
                    <el-icon class="his-del" @click.stop="deleteConversation(c.id)"><Delete /></el-icon>
                  </div>
                  <div v-if="!conversations.length" class="history-empty">暂无记录</div>
                </div>
                <el-button size="small" type="primary" class="new-conv-btn" @click="newConversation">
                  ＋ 新对话
                </el-button>
              </div>
            </transition>

            <!-- 消息列表 -->
            <div class="chat-body" ref="chatBodyRef">
              <div v-if="!messages.length" class="chat-empty">
                <svg-icon icon-class="ai" style="font-size: 48px; color: #ddd; margin-bottom: 12px" />
                <p>您好！我是万科养老助手</p>
                <p class="empty-hint">有任何问题都可以随时向我咨询～</p>
              </div>
              <div v-for="(msg, index) in messages" :key="index" class="message-row" :class="msg.role">
                <div class="message-avatar">
                  <svg-icon v-if="msg.role === 'assistant'" icon-class="ai" style="font-size: 18px" />
                  <el-avatar v-else :size="32" :src="userAvatar || undefined" icon="UserFilled" />
                </div>
                <div class="message-bubble" v-html="msg.content"></div>
              </div>
              <div v-if="loading" class="message-row assistant">
                <div class="message-avatar">
                  <svg-icon icon-class="ai" style="font-size: 18px" />
                </div>
                <div class="message-bubble loading-bubble"><span v-if="thinking" class="thinking-text">{{ thinking }}</span><span v-else class="dot-pulse"></span></div>
              </div>
            </div>
          </div>

          <!-- 底部输入 -->
          <div class="chat-footer">
            <el-input v-model="inputText" type="textarea" :rows="2"
              placeholder="请输入您的问题..." :disabled="loading"
              @keydown.enter.exact.prevent="sendMessage" resize="none" />
            <div class="chat-footer-actions">
              <span class="footer-tip">按 Enter 发送</span>
              <el-button type="primary" :loading="loading" @click="sendMessage" :disabled="!inputText.trim()">
                发送
              </el-button>
            </div>
          </div>
        </div>

        <!-- 缩放手柄（在内容区域外，不被overflow裁剪） -->
        <div class="resize-handle" @mousedown.prevent="startResize"></div>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { ref, computed, nextTick } from 'vue'
import { Delete, Minus, Close, Plus, List } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { sendChatMessageStream, createSession } from '@/api/ai/assistant'
import useUserStore from '@/store/modules/user'

// ================== 状态 ==================
const visible = ref(false)
const loading = ref(false)
const thinking = ref('')
const inputText = ref('')
const messages = ref([])
const sessionId = ref('')
const chatBodyRef = ref(null)
const showHistory = ref(false)
const conversations = ref([])
const currentConvId = ref('')

// 位置 + 尺寸
const dragPosition = ref({ x: 0, y: 0 })
const windowSize = ref({ width: 420, height: 600 })

const userStore = useUserStore()
const userAvatar = computed(() => userStore.avatar)

const STORAGE_CONV = 'zzyl_ai_conv'
const STORAGE_SIZE = 'zzyl_ai_size'
const STORAGE_POS = 'zzyl_ai_pos'

// ================== 计算属性 ==================
const btnStyle = computed(() => ({
  transform: `translate(${dragPosition.value.x}px, ${dragPosition.value.y}px)`
}))
const windowStyle = computed(() => ({
  width: windowSize.value.width + 'px',
  height: windowSize.value.height + 'px',
  transform: `translate(${dragPosition.value.x}px, ${dragPosition.value.y}px)`
}))

// ================== 初始化 ==================
function loadStorage() {
  try {
    const c = localStorage.getItem(STORAGE_CONV)
    if (c) conversations.value = JSON.parse(c)
    const s = localStorage.getItem(STORAGE_SIZE)
    if (s) windowSize.value = { ...windowSize.value, ...JSON.parse(s) }
    const p = localStorage.getItem(STORAGE_POS)
    if (p) dragPosition.value = { ...dragPosition.value, ...JSON.parse(p) }
  } catch (_) {}
}
function saveConv() {
  try { localStorage.setItem(STORAGE_CONV, JSON.stringify(conversations.value)) } catch (_) {}
}
function saveSize() {
  try { localStorage.setItem(STORAGE_SIZE, JSON.stringify(windowSize.value)) } catch (_) {}
}
function savePos() {
  try { localStorage.setItem(STORAGE_POS, JSON.stringify(dragPosition.value)) } catch (_) {}
}
function genId() { return Date.now().toString(36) + Math.random().toString(36).slice(2, 8) }
function convTitle(msgs) {
  for (const m of msgs) if (m.role === 'user') return m.content.length > 20 ? m.content.slice(0, 20) + '…' : m.content
  return '新对话'
}

// 加载历史
loadStorage()

// ================== 历史对话管理 ==================
function saveCurrentConv() {
  const i = conversations.value.findIndex(c => c.id === currentConvId.value)
  if (i >= 0) {
    conversations.value[i].messages = JSON.parse(JSON.stringify(messages.value))
    conversations.value[i].title = convTitle(messages.value)
    conversations.value[i].updatedAt = Date.now()
    // 移到最前
    const c = conversations.value.splice(i, 1)[0]
    conversations.value.unshift(c)
    saveConv()
  }
}

function createNewConv() {
  const id = genId()
  conversations.value.unshift({ id, title: '新对话', messages: [], createdAt: Date.now() })
  currentConvId.value = id
  messages.value = []
  sessionId.value = ''
  saveConv()
}

function newConversation() {
  if (messages.value.length) saveCurrentConv()
  createNewConv()
  createNewSession()
}

function switchConversation(id) {
  if (currentConvId.value && messages.value.length) saveCurrentConv()
  const c = conversations.value.find(c => c.id === id)
  if (!c) return
  currentConvId.value = id
  messages.value = c.messages.length ? JSON.parse(JSON.stringify(c.messages)) : []
  // 移到最前
  const i = conversations.value.findIndex(x => x.id === id)
  if (i > 0) { const x = conversations.value.splice(i, 1)[0]; conversations.value.unshift(x); saveConv() }
  createNewSession()
}

function deleteConversation(id) {
  conversations.value = conversations.value.filter(c => c.id !== id)
  saveConv()
  if (id === currentConvId.value) {
    if (conversations.value.length) switchConversation(conversations.value[0].id)
    else createNewConv()
  }
}

// 默认初始对话
if (!conversations.value.length) createNewConv()
else switchConversation(conversations.value[0].id)

// ================== 窗口拖拽 ==================
let isDrag = false, sx = 0, sy = 0, ox = 0, oy = 0
function startHeaderDrag(e) {
  if (e.target.closest('.chat-header-actions') || e.target.closest('.header-btn')) return
  isDrag = true; sx = e.clientX; sy = e.clientY; ox = dragPosition.value.x; oy = dragPosition.value.y
  document.addEventListener('mousemove', onMove); document.addEventListener('mouseup', onEnd)
}
function onMove(e) {
  if (!isDrag) return
  dragPosition.value = { x: ox + e.clientX - sx, y: oy + e.clientY - sy }
}
function onEnd() {
  if (!isDrag) return; isDrag = false
  document.removeEventListener('mousemove', onMove); document.removeEventListener('mouseup', onEnd)
  savePos()
}

// ================== 窗口缩放 ==================
let isResize = false, rsx = 0, rsy = 0, row = 0, roh = 0
function startResize(e) {
  isResize = true; rsx = e.clientX; rsy = e.clientY; row = windowSize.value.width; roh = windowSize.value.height
  document.addEventListener('mousemove', onResize); document.addEventListener('mouseup', onResizeEnd)
}
function onResize(e) {
  if (!isResize) return
  let w = row + e.clientX - rsx, h = roh + e.clientY - rsy
  w = Math.min(800, Math.max(320, w))
  h = Math.min(900, Math.max(400, h))
  windowSize.value = { width: w, height: h }
}
function onResizeEnd() {
  if (!isResize) return; isResize = false
  document.removeEventListener('mousemove', onResize); document.removeEventListener('mouseup', onResizeEnd)
  saveSize()
}

// ================== 消息 ==================
function toggleChat() {
  if (!visible.value) createNewSession()
  visible.value = !visible.value
}

async function createNewSession() {
  try { const r = await createSession(); sessionId.value = r.data || '' } catch (_) { sessionId.value = '' }
}

let activeStream = null

async function sendMessage() {
  const text = inputText.value.trim()
  if (!text || loading.value) return
  messages.value.push({ role: 'user', content: text })
  inputText.value = ''
  loading.value = true
  thinking.value = ''
  scrollToBottom()
  let assistantMsg = null
  try {
    activeStream = sendChatMessageStream(
      { sessionId: sessionId.value, message: text },
      {
        // 增量文本：追加到当前气泡（打字机效果）
        delta: (d) => {
          if (!assistantMsg) {
            assistantMsg = { role: 'assistant', content: '' }
            messages.value.push(assistantMsg)
          }
          assistantMsg.content += d
          scrollToBottom()
        },
        // 状态提示（工具查询等待期）
        status: (s) => { thinking.value = s },
        error: (msg) => {
          if (!assistantMsg) {
            assistantMsg = { role: 'assistant', content: msg || '抱歉，服务暂时不可用，请稍后再试。' }
            messages.value.push(assistantMsg)
          }
        },
        done: () => { loading.value = false; thinking.value = '' }
      }
    )
    await activeStream.task
  } catch (_) {
    if (!assistantMsg) {
      messages.value.push({ role: 'assistant', content: '抱歉，服务暂时不可用，请稍后再试。' })
    }
  } finally {
    activeStream = null
    loading.value = false
    thinking.value = ''
    scrollToBottom()
    nextTick(() => saveCurrentConv())
  }
}

function clearMessages() {
  if (activeStream) activeStream.abort() // 中断正在进行的流式请求
  messages.value = []; createNewSession(); saveCurrentConv()
  ElMessage.success('已清空对话')
}

function scrollToBottom() {
  nextTick(() => { if (chatBodyRef.value) chatBodyRef.value.scrollTop = chatBodyRef.value.scrollHeight })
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

/* ===== 浮动按钮 ===== */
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
  &:hover { transform: scale(1.05); box-shadow: 0 6px 24px rgba(64, 158, 255, 0.5); }
  &.is-active {
    background: #e74c3c; padding: 10px; border-radius: 50%;
    box-shadow: 0 4px 16px rgba(231, 76, 60, 0.4);
    &:hover { background: #c0392b; }
  }
  .assistant-btn-inner { display: flex; align-items: center; justify-content: center; }
  .assistant-btn-label { color: #fff; font-size: 14px; font-weight: 500; letter-spacing: 1px; }
}

/* ===== 聊天窗口 ===== */
.assistant-chat-window {
  position: absolute;
  right: 0;
  bottom: 60px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 40px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  user-select: none;
}
.chat-content {
  display: flex;
  flex-direction: column;
  height: 100%;
  overflow: hidden;
  border-radius: 16px;
}

/* ===== 头部 ===== */
.chat-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background: linear-gradient(135deg, #409EFF, #3375b9);
  color: #fff;
  flex-shrink: 0;
  cursor: grab;
  &:active { cursor: grabbing; }
  .chat-header-left {
    display: flex; align-items: center; font-size: 15px; font-weight: 600;
    .header-btn { cursor: pointer; font-size: 18px; margin-right: 10px; opacity: 0.85; &:hover { opacity: 1; } }
  }
  .chat-header-actions {
    display: flex; gap: 6px;
    .action-icon { cursor: pointer; font-size: 16px; opacity: 0.8; &:hover { opacity: 1; } }
  }
}

/* ===== 主区域 ===== */
.chat-main {
  flex: 1; min-height: 0; display: flex; overflow: hidden;
}

/* ===== 历史侧栏 ===== */
.history-sidebar {
  width: 210px; flex-shrink: 0; border-right: 1px solid #eee;
  background: #fafbfc; display: flex; flex-direction: column;
  .history-header {
    display: flex; align-items: center; justify-content: space-between;
    padding: 10px 12px; border-bottom: 1px solid #eee;
    font-size: 13px; font-weight: 600; color: #333;
    .close-his { cursor: pointer; font-size: 15px; color: #999; &:hover { color: #333; } }
  }
  .history-list {
    flex: 1; overflow-y: auto; padding: 6px;
    &::-webkit-scrollbar { width: 3px; }
    &::-webkit-scrollbar-thumb { background: #d0d5dd; border-radius: 3px; }
  }
  .history-item {
    display: flex; align-items: center; justify-content: space-between;
    padding: 7px 8px; border-radius: 6px; cursor: pointer; margin-bottom: 2px;
    font-size: 12px; transition: background 0.2s;
    &:hover { background: #e8f0fe; .his-del { opacity: 1; } }
    &.active { background: #dbeafe; color: #2563eb; font-weight: 600; }
  }
  .his-title { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; flex: 1; }
  .his-del { opacity: 0; font-size: 13px; color: #999; cursor: pointer; flex-shrink: 0; margin-left: 4px; &:hover { color: #e74c3c; } }
  .history-empty { padding: 20px; text-align: center; color: #bbb; font-size: 12px; }
  .new-conv-btn { margin: 8px; width: calc(100% - 16px); }
}

.slide-left-enter-active, .slide-left-leave-active { transition: all 0.2s ease; }
.slide-left-enter-from, .slide-left-leave-to { width: 0; opacity: 0; overflow: hidden; padding: 0; }

/* ===== 消息 ===== */
.chat-body {
  flex: 1; padding: 16px; overflow-y: auto; background: #f5f7fa;
  &::-webkit-scrollbar { width: 4px; }
  &::-webkit-scrollbar-thumb { background: #d0d5dd; border-radius: 4px; }
}
.chat-empty {
  display: flex; flex-direction: column; align-items: center; justify-content: center; height: 100%; color: #999;
  p { margin: 4px 0; font-size: 14px; }
  .empty-hint { font-size: 12px; color: #bbb; }
}
.message-row {
  display: flex; gap: 10px; margin-bottom: 16px;
  &.user { flex-direction: row-reverse; .message-bubble { background: #409EFF; color: #fff; border-radius: 16px 4px 16px 16px; } }
  &.assistant { .message-bubble { background: #fff; color: #333; border-radius: 4px 16px 16px 16px; box-shadow: 0 1px 4px rgba(0,0,0,0.06); } }
  .message-avatar {
    width: 32px; height: 32px; border-radius: 50%;
    display: flex; align-items: center; justify-content: center; background: #e8f0fe; flex-shrink: 0;
  }
  .message-bubble { max-width: 75%; padding: 10px 14px; font-size: 14px; line-height: 1.6; word-break: break-word; white-space: pre-wrap; }
}
.loading-bubble { display: flex; align-items: center; padding: 12px 18px !important; }
.thinking-text { font-size: 13px; color: #909399; }
.dot-pulse {
  display: inline-block; width: 8px; height: 8px; background: #409EFF; border-radius: 50%;
  animation: pulse 1.2s infinite; position: relative;
  &::before, &::after {
    content: ''; position: absolute; width: 8px; height: 8px; background: #409EFF; border-radius: 50%; animation: pulse 1.2s infinite;
  }
  &::before { left: -14px; animation-delay: 0.2s; }
  &::after { left: 14px; animation-delay: 0.4s; }
}
@keyframes pulse { 0%,60%,100% { opacity: 0.3; } 30% { opacity: 1; } }

/* ===== 底部 ===== */
.chat-footer {
  padding: 12px 16px; border-top: 1px solid #eee; background: #fff; flex-shrink: 0;
  .chat-footer-actions { display: flex; align-items: center; justify-content: space-between; margin-top: 8px; }
  .footer-tip { font-size: 12px; color: #bbb; }
}

/* ===== 缩放手柄 ===== */
.resize-handle {
  position: absolute; right: 0; bottom: 0;
  width: 16px; height: 16px; cursor: nwse-resize; z-index: 10;
  &::after {
    content: ''; position: absolute; right: 3px; bottom: 3px;
    width: 8px; height: 8px; border-right: 2px solid #bbb; border-bottom: 2px solid #bbb;
  }
  &:hover::after { border-color: #409EFF; }
}

/* ===== 动画 ===== */
.chat-fade-enter-active, .chat-fade-leave-active { transition: all 0.3s ease; }
.chat-fade-enter-from, .chat-fade-leave-to { opacity: 0; transform: translateY(20px) scale(0.95); }
</style>
