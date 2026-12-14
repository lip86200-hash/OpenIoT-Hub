<template>
  <div>
    <el-row :gutter="16">
      <el-col :span="4" v-for="card in statCards" :key="card.label">
        <el-card shadow="hover">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-val" :style="{ color: card.color }">{{ card.value }}</div>
        </el-card>
      </el-col>
      <el-col :span="4">
        <el-card shadow="hover">
          <div class="stat-label">WebSocket 状态</div>
          <div class="stat-val" :style="{ color: wsConnected ? '#67c23a' : '#f56c6c', fontSize: '18px', lineHeight: '36px' }">
            {{ wsConnected ? '实时已连接' : '重连中...' }}
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="15">
        <el-card header="实时温湿度曲线">
          <div ref="chartRef" style="height: 360px"></div>
        </el-card>
      </el-col>
      <el-col :span="9">
        <el-card header="最近告警">
          <el-table :data="recentAlerts" size="small" height="360">
            <el-table-column prop="severity" label="级别" width="90" />
            <el-table-column prop="message" label="内容" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="90" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import * as echarts from 'echarts'
import http from '../api/http'

const summary = ref<any>({
  totalDevices: 0,
  onlineDevices: 0,
  offlineDevices: 0,
  todayTelemetry: 0,
  openAlerts: 0,
  recentAlerts: [],
  latestTelemetry: [],
})
const wsConnected = ref(false)
const chartRef = ref<HTMLElement | null>(null)
let chart: echarts.ECharts | null = null
let ws: WebSocket | null = null
let reconnectTimer: number | null = null

const recentAlerts = computed(() => summary.value.recentAlerts || [])
const statCards = computed(() => [
  { label: '设备总数', value: summary.value.totalDevices, color: '#303133' },
  { label: '在线设备', value: summary.value.onlineDevices, color: '#67c23a' },
  { label: '离线设备', value: summary.value.offlineDevices, color: '#909399' },
  { label: '今日上报量', value: summary.value.todayTelemetry, color: '#409eff' },
  { label: '未处理告警', value: summary.value.openAlerts, color: '#f56c6c' },
])

function renderChart() {
  if (!chart) return
  const points = [...(summary.value.latestTelemetry || [])].reverse()
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['温度 (°C)', '湿度 (%)'] },
    xAxis: { type: 'category', data: points.map((p: any) => String(p.ts || '').slice(11, 19)) },
    yAxis: { type: 'value' },
    series: [
      { name: '温度 (°C)', type: 'line', smooth: true, data: points.map((p: any) => p.temperature) },
      { name: '湿度 (%)', type: 'line', smooth: true, data: points.map((p: any) => p.humidity) },
    ],
  })
}

async function loadSummary() {
  summary.value = await http.get('/dashboard/summary')
  renderChart()
}

function connectWs() {
  const proto = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
  ws = new WebSocket(`${proto}//${window.location.host}/ws/realtime`)
  ws.onopen = () => {
    wsConnected.value = true
  }
  ws.onmessage = (ev) => {
    try {
      const msg = JSON.parse(ev.data)
      if (msg.type === 'telemetry' && msg.data?.telemetry) {
        const list = [msg.data.telemetry, ...(summary.value.latestTelemetry || [])].slice(0, 20)
        summary.value.latestTelemetry = list
        summary.value.todayTelemetry = (summary.value.todayTelemetry || 0) + 1
        renderChart()
      } else if (msg.type === 'alert' && msg.data?.alert) {
        summary.value.recentAlerts = [msg.data.alert, ...(summary.value.recentAlerts || [])].slice(0, 10)
        summary.value.openAlerts = (summary.value.openAlerts || 0) + 1
      } else if (msg.type === 'device_status') {
        loadSummary()
      }
    } catch {
      // ignore malformed ws message
    }
  }
  ws.onclose = () => {
    wsConnected.value = false
    reconnectTimer = window.setTimeout(connectWs, 3000)
  }
}

onMounted(() => {
  if (chartRef.value) {
    chart = echarts.init(chartRef.value)
  }
  loadSummary()
  connectWs()
})

onUnmounted(() => {
  if (reconnectTimer) clearTimeout(reconnectTimer)
  ws?.close()
  chart?.dispose()
})
</script>

<style scoped>
.stat-label {
  font-size: 13px;
  color: #909399;
}
.stat-val {
  font-size: 28px;
  font-weight: 700;
  margin-top: 6px;
}
</style>
