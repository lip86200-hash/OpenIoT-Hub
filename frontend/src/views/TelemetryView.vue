<template>
  <el-card>
    <template #header>
      <div class="toolbar">
        <div class="filters">
          <span>历史遥测数据</span>
          <el-select v-model="selectedDeviceId" clearable placeholder="全部设备" style="width: 220px" @change="loadData">
            <el-option v-for="d in devices" :key="d.id" :label="`${d.deviceName} (${d.deviceKey})`" :value="d.id" />
          </el-select>
        </div>
        <div>
          <el-button @click="loadData">刷新</el-button>
          <el-button type="success" @click="onExportCsv">导出 CSV</el-button>
        </div>
      </div>
    </template>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="deviceId" label="设备ID" width="90" />
      <el-table-column prop="sequence" label="Sequence" width="110" />
      <el-table-column prop="temperature" label="温度 (°C)" width="110" />
      <el-table-column prop="humidity" label="湿度 (%)" width="110" />
      <el-table-column prop="propertiesJson" label="原始属性 JSON" show-overflow-tooltip />
      <el-table-column prop="ts" label="上报时间" width="190" />
    </el-table>

    <div style="margin-top: 16px; display: flex; justify-content: flex-end">
      <el-pagination
        v-model:current-page="pageNum"
        :page-size="pageSize"
        :total="total"
        layout="total, prev, pager, next"
        @current-change="loadData"
      />
    </div>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import http from '../api/http'

const loading = ref(false)
const rows = ref<any[]>([])
const devices = ref<any[]>([])
const selectedDeviceId = ref<number | undefined>(undefined)
const pageNum = ref(1)
const pageSize = 20
const total = ref(0)

async function loadDevices() {
  const page: any = await http.get('/devices', { params: { pageNum: 1, pageSize: 100 } })
  devices.value = page.records || []
}

async function loadData() {
  loading.value = true
  try {
    const page: any = await http.get('/telemetry/history', {
      params: { deviceId: selectedDeviceId.value, pageNum: pageNum.value, pageSize },
    })
    rows.value = page.records || []
    total.value = page.total || 0
  } finally {
    loading.value = false
  }
}

async function onExportCsv() {
  const blob: any = await http.get('/telemetry/export', {
    params: { deviceId: selectedDeviceId.value },
    responseType: 'blob',
  })
  const url = URL.createObjectURL(new Blob([blob], { type: 'text/csv;charset=utf-8;' }))
  const a = document.createElement('a')
  a.href = url
  a.download = 'telemetry_export.csv'
  a.click()
  URL.revokeObjectURL(url)
}

onMounted(() => {
  loadDevices()
  loadData()
})
</script>

<style scoped>
.toolbar, .filters {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}
</style>
