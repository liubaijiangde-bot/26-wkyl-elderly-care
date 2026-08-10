import request from '@/utils/request'

// ==================== AI 报警智能分析 ====================

// 批量分析报警数据（AI生成逐条处理建议，可选回填 processingResult 并标记已处理）
// data: { alertIds: [], autoHandle: true, limit: 20 }，alertIds 为空时自动取未处理报警
export function aiAnalyzeAlerts(data) {
  return request({
    url: '/ai/alert-analysis/analyze',
    method: 'post',
    data: data
  })
}

// 生成 AI 护理日报（当日报警统计 + AI 异常摘要与处理建议）
// data: { date: 'yyyy-MM-dd' }，date 为空默认今天
export function aiDailyReport(data) {
  return request({
    url: '/ai/alert-analysis/daily-report',
    method: 'post',
    data: data
  })
}

// ==================== AI 健康周报 ====================

// 生成 AI 健康周报（设备时序图表数据 + AI 自然语言报告）
// data: { iotId, elderName, date }，date 为空默认本周
export function aiWeeklyReport(data) {
  return request({
    url: '/ai/health-report/weekly',
    method: 'post',
    data: data
  })
}

// 查询设备具备的监测功能（用于展示可选指标）
export function aiDeviceFunctions(iotId) {
  return request({
    url: '/ai/health-report/functions',
    method: 'get',
    params: { iotId }
  })
}