<template>
  <el-dialog v-model="visible" title="AI 报警智能分析" width="880px" destroy-on-close @closed="handleClosed">
    <el-tabs v-model="activeTab">
      <!-- ========== Tab1: 报警智能分析 ========== -->
      <el-tab-pane label="报警智能分析" name="analyze">
        <el-form :inline="true">
          <el-form-item label="分析范围">
            <el-radio-group v-model="scope">
              <el-radio value="unhandled">全部未处理报警</el-radio>
              <el-radio value="page">本页未处理报警</el-radio>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="自动处理">
            <el-switch v-model="autoHandle" active-text="回填处理结果并标记已处理" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="analyzing" icon="MagicStick" @click="handleAnalyze">
              {{ analyzing ? 'AI 分析中...' : '开始 AI 分析' }}
            </el-button>
          </el-form-item>
        </el-form>

        <template v-if="analyzeResult">
          <el-alert :title="'共分析 ' + analyzeResult.total + ' 条，AI 已回填 ' + analyzeResult.handled + ' 条处理建议'" type="success" :closable="false" class="mb10" />
          <el-alert v-if="analyzeResult.summary" :title="'异常摘要：' + analyzeResult.summary" type="info" :closable="false" class="mb10" />
          <el-table :data="analyzeResult.items" border size="small" max-height="360">
            <el-table-column prop="deviceName" label="设备名称" width="130" show-overflow-tooltip />
            <el-table-column prop="alertReason" label="报警原因" width="180" show-overflow-tooltip />
            <el-table-column prop="dataValue" label="数据值" width="90" />
            <el-table-column label="优先级" width="80" align="center">
              <template #default="scope">
                <el-tag :type="priorityType(scope.row.priority)" size="small">{{ scope.row.priority || '--' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="suggestion" label="AI处理建议" show-overflow-tooltip />
            <el-table-column prop="action" label="处置动作" width="160" show-overflow-tooltip />
          </el-table>
        </template>
      </el-tab-pane>

      <!-- ========== Tab2: AI 护理日报 ========== -->
      <el-tab-pane label="AI 护理日报" name="daily">
        <el-form :inline="true">
          <el-form-item label="日期">
            <el-date-picker v-model="dailyDate" type="date" value-format="YYYY-MM-DD" placeholder="默认今天" style="width: 160px" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="reporting" icon="Document" @click="handleDailyReport">生成护理日报</el-button>
          </el-form-item>
        </el-form>

        <template v-if="dailyResult">
          <el-descriptions :column="4" border size="small" class="mb10">
            <el-descriptions-item label="报警总数">{{ dailyResult.total }}</el-descriptions-item>
            <el-descriptions-item label="未处理">{{ dailyResult.unhandled }}</el-descriptions-item>
            <el-descriptions-item label="老人异常">{{ (dailyResult.byType && dailyResult.byType[0]) || 0 }}</el-descriptions-item>
            <el-descriptions-item label="设备异常">{{ (dailyResult.byType && dailyResult.byType[1]) || 0 }}</el-descriptions-item>
          </el-descriptions>
          <div class="daily-report" v-html="renderReport(dailyResult.aiReport)"></div>
        </template>
      </el-tab-pane>
    </el-tabs>
  </el-dialog>
</template>

<script setup>
import { aiAnalyzeAlerts, aiDailyReport } from '@/api/ai/analysis'
import { getCurrentInstance } from 'vue'

const { proxy } = getCurrentInstance()
const emit = defineEmits(['refresh', 'closed'])

// 本页未处理报警ID（父组件传入）
const props = defineProps({
  pageUnhandledIds: { type: Array, default: () => [] }
})

const visible = ref(false)
const activeTab = ref('analyze')
const scope = ref('unhandled')
const autoHandle = ref(true)
const analyzing = ref(false)
const analyzeResult = ref(null)
const reporting = ref(false)
const dailyResult = ref(null)
const dailyDate = ref('')

function open() {
  visible.value = true
  activeTab.value = 'analyze'
  analyzeResult.value = null
  dailyResult.value = null
  dailyDate.value = ''
}

async function handleAnalyze() {
  analyzing.value = true
  analyzeResult.value = null
  try {
    const ids = scope.value === 'page' ? props.pageUnhandledIds : []
    const res = await aiAnalyzeAlerts({ alertIds: ids, autoHandle: autoHandle.value, limit: 20 })
    analyzeResult.value = res.data
    emit('refresh')
  } catch (e) {
    proxy.$modal.msgError((e && e.msg) || 'AI 报警分析失败')
  } finally {
    analyzing.value = false
  }
}

async function handleDailyReport() {
  reporting.value = true
  dailyResult.value = null
  try {
    const res = await aiDailyReport({ date: dailyDate.value })
    dailyResult.value = res.data
  } catch (e) {
    proxy.$modal.msgError((e && e.msg) || '护理日报生成失败')
  } finally {
    reporting.value = false
  }
}

function priorityType(p) {
  if (p === '高') return 'danger'
  if (p === '中') return 'warning'
  return 'info'
}

function renderReport(text) {
  if (!text) return ''
  const esc = (s) => s.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;')
  const lines = esc(text).split('\n')
  let html = ''
  for (const line of lines) {
    const t = line.trim()
    if (!t) continue
    if (/^#{1,4}\s/.test(t)) {
      const level = t.match(/^#+/)[0].length
      html += `<div class="md-h${Math.min(level, 4)}">${t.replace(/^#+\s*/, '')}</div>`
    } else if (/^[-*]\s/.test(t)) {
      html += `<div class="md-li">• ${t.replace(/^[-*]\s*/, '')}</div>`
    } else {
      html += `<div class="md-p">${t}</div>`
    }
  }
  return html
}

function handleClosed() {
  emit('closed')
}

defineExpose({ open })
</script>

<style lang="scss" scoped>
.mb10 {
  margin-bottom: 10px;
}
.daily-report {
  line-height: 1.9;
  font-size: 14px;
  color: #303133;
  white-space: normal;
  border: 1px solid #ebeef5;
  border-radius: 6px;
  padding: 12px 16px;
  background: #fafafa;
  max-height: 420px;
  overflow: auto;
  :deep(.md-h1),
  :deep(.md-h2) {
    font-size: 17px;
    font-weight: 700;
    margin: 12px 0 6px;
    color: #1f2d3d;
  }
  :deep(.md-h3),
  :deep(.md-h4) {
    font-size: 15px;
    font-weight: 600;
    margin: 10px 0 4px;
    color: #1f2d3d;
  }
  :deep(.md-li) {
    margin: 4px 0;
    padding-left: 4px;
  }
  :deep(.md-p) {
    margin: 6px 0;
  }
}
</style>