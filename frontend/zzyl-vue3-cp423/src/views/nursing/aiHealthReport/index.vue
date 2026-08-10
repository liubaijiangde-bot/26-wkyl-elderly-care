<template>
  <div class="app-container">
    <!-- 查询条件 -->
    <el-form :inline="true" class="report-form">
      <el-form-item label="智能设备">
        <el-select v-model="query.iotId" filterable placeholder="请选择智能床位/设备" style="width: 260px" @change="handleDeviceChange">
          <el-option v-for="d in deviceList" :key="d.iotId" :label="d.deviceName + (d.nickname ? '（' + d.nickname + '）' : '')" :value="d.iotId" />
        </el-select>
      </el-form-item>
      <el-form-item label="老人姓名">
        <el-input v-model="query.elderName" placeholder="可选，用于关联健康评估" clearable style="width: 180px" />
      </el-form-item>
      <el-form-item label="周">
        <el-date-picker v-model="query.date" type="date" value-format="YYYY-MM-DD" placeholder="选择周内任意一天" style="width: 180px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="MagicStick" :loading="loading" @click="handleGenerate">生成 AI 健康周报</el-button>
      </el-form-item>
    </el-form>

    <!-- 设备功能提示 -->
    <el-alert v-if="functionList.length" type="info" :closable="false" class="func-alert"
      :title="'该设备监测指标：' + functionList.map(f => f.functionId).join(' / ')" />

    <!-- 空态 -->
    <el-empty v-if="!report && !loading" description="选择智能设备后点击「生成 AI 健康周报」，即可获得设备时序图表 + AI 自然语言健康分析" />

    <!-- 报告结果 -->
    <template v-if="report">
      <el-card shadow="never" class="report-card">
        <template #header>
          <div class="card-header">
            <span><b>AI 健康周报</b>（{{ report.weekStart }} ~ {{ report.weekEnd }}）</span>
            <span v-if="report.elderName" class="elder-tag">{{ report.elderName }}</span>
          </div>
        </template>
        <div ref="chartRef" class="trend-chart"></div>
      </el-card>

      <el-row :gutter="16" v-if="report.assessment">
        <el-col :span="24">
          <el-card shadow="never" class="report-card">
            <template #header><span><b>健康评估上下文</b></span></template>
            <el-descriptions :column="4" border size="small">
              <el-descriptions-item label="健康评分">{{ report.assessment.healthScore || '--' }}</el-descriptions-item>
              <el-descriptions-item label="风险等级">{{ report.assessment.riskLevel || '--' }}</el-descriptions-item>
              <el-descriptions-item label="护理等级">{{ report.assessment.nursingLevelName || '--' }}</el-descriptions-item>
              <el-descriptions-item label="评估时间">{{ report.assessment.assessmentTime || '--' }}</el-descriptions-item>
              <el-descriptions-item label="异常分析" :span="2">{{ report.assessment.abnormalAnalysis || '--' }}</el-descriptions-item>
              <el-descriptions-item label="报告总结" :span="2">{{ report.assessment.reportSummary || '--' }}</el-descriptions-item>
            </el-descriptions>
          </el-card>
        </el-col>
      </el-row>

      <el-card shadow="never" class="report-card">
        <template #header><span><b>AI 分析文案</b></span></template>
        <div class="ai-report" v-html="renderReport(report.aiReport)"></div>
      </el-card>
    </template>
  </div>
</template>

<script setup name="AiHealthReport">
import * as echarts from 'echarts'
import { aiWeeklyReport, aiDeviceFunctions } from '@/api/ai/analysis'
import { listDevice } from '@/api/nursing/device'
import { getCurrentInstance } from 'vue'

const { proxy } = getCurrentInstance()

const deviceList = ref([])
const functionList = ref([])
const loading = ref(false)
const report = ref(null)
const chartRef = ref(null)
let chartInstance = null

const query = reactive({
  iotId: '',
  elderName: '',
  date: ''
})

// 加载设备列表（智能床位/设备）
async function loadDevices() {
  try {
    const res = await listDevice({ pageNum: 1, pageSize: 200 })
    deviceList.value = res.rows || []
  } catch (e) {
    proxy.$modal.msgError('设备列表加载失败')
  }
}

async function handleDeviceChange(iotId) {
  report.value = null
  if (!iotId) {
    functionList.value = []
    return
  }
  try {
    const res = await aiDeviceFunctions(iotId)
    functionList.value = res.data || []
  } catch (e) {
    functionList.value = []
  }
}

async function handleGenerate() {
  if (!query.iotId) {
    proxy.$modal.msgWarning('请先选择智能设备')
    return
  }
  loading.value = true
  report.value = null
  try {
    const res = await aiWeeklyReport({
      iotId: query.iotId,
      elderName: query.elderName,
      date: query.date
    })
    report.value = res.data
    nextTick(() => renderChart())
  } catch (e) {
    proxy.$modal.msgError((e && e.msg) || '健康周报生成失败')
  } finally {
    loading.value = false
  }
}

// 渲染多指标时序折线图
function renderChart() {
  if (!chartRef.value || !report.value || !report.value.chartData) return
  if (!chartInstance) chartInstance = echarts.init(chartRef.value)
  const chartData = report.value.chartData
  const first = Object.values(chartData)[0]
  const dates = first ? first.dates : []
  const series = Object.values(chartData).map((s) => ({
    name: s.label,
    type: 'line',
    smooth: true,
    connectNulls: true,
    data: s.values
  }))
  chartInstance.setOption({
    title: { text: '本周健康指标趋势', left: 'center', textStyle: { fontSize: 15 } },
    tooltip: { trigger: 'axis' },
    legend: { bottom: 0, data: series.map((s) => s.name) },
    grid: { left: 50, right: 30, top: 50, bottom: 50 },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: { type: 'value' },
    series
  })
}

// 极简 Markdown 渲染（标题/加粗/列表/换行）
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

onMounted(loadDevices)
onBeforeUnmount(() => {
  if (chartInstance) chartInstance.dispose()
})
</script>

<style lang="scss" scoped>
.report-form {
  margin-bottom: 8px;
}
.func-alert {
  margin-bottom: 12px;
}
.report-card {
  margin-bottom: 16px;
}
.card-header {
  display: flex;
  align-items: center;
  gap: 12px;
}
.elder-tag {
  font-size: 12px;
  color: #409eff;
  background: #ecf5ff;
  border-radius: 4px;
  padding: 2px 8px;
}
.trend-chart {
  width: 100%;
  height: 380px;
}
.ai-report {
  line-height: 1.9;
  font-size: 14px;
  color: #303133;
  white-space: normal;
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