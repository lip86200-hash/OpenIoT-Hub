<template>
  <el-tabs v-model="activeTab">
    <el-tab-pane label="告警记录" name="records">
      <el-card>
        <el-table :data="records" v-loading="loading">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="severity" label="级别" width="100" />
          <el-table-column prop="metric" label="指标" width="110" />
          <el-table-column prop="triggerValue" label="触发值" width="100" />
          <el-table-column prop="message" label="告警内容" show-overflow-tooltip />
          <el-table-column prop="status" label="状态" width="100" />
          <el-table-column prop="triggeredAt" label="触发时间" width="180" />
          <el-table-column label="操作" width="150">
            <template #default="{ row }">
              <el-button v-if="row.status === 'OPEN'" link type="primary" @click="onAck(row.id)">确认</el-button>
              <el-button v-if="row.status !== 'RESOLVED'" link type="success" @click="onResolve(row.id)">恢复</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-tab-pane>

    <el-tab-pane label="告警规则配置" name="rules">
      <el-card>
        <template #header>
          <div class="toolbar">
            <span>告警规则</span>
            <el-button type="primary" @click="ruleVisible = true">新增规则</el-button>
          </div>
        </template>
        <el-table :data="rules">
          <el-table-column prop="id" label="ID" width="70" />
          <el-table-column prop="ruleName" label="规则名称" />
          <el-table-column prop="metric" label="指标" width="120" />
          <el-table-column prop="operator" label="条件" width="90" />
          <el-table-column prop="threshold" label="阈值" width="100" />
          <el-table-column prop="severity" label="级别" width="100" />
          <el-table-column label="启用" width="90">
            <template #default="{ row }">
              <el-switch :model-value="row.enabled === 1" @change="(val: any) => toggleRule(row.id, val ? 1 : 0)" />
            </template>
          </el-table-column>
          <el-table-column label="操作" width="90">
            <template #default="{ row }">
              <el-button link type="danger" @click="deleteRule(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-tab-pane>

    <el-dialog v-model="ruleVisible" title="新增告警规则" width="460px">
      <el-form :model="ruleForm" label-width="90px">
        <el-form-item label="规则名称">
          <el-input v-model="ruleForm.ruleName" placeholder="如：高温告警" />
        </el-form-item>
        <el-form-item label="监控指标">
          <el-select v-model="ruleForm.metric" style="width: 100%">
            <el-option label="温度 (temperature)" value="temperature" />
            <el-option label="湿度 (humidity)" value="humidity" />
            <el-option label="设备离线 (offline)" value="offline" />
          </el-select>
        </el-form-item>
        <el-form-item label="比较条件">
          <el-select v-model="ruleForm.operator" style="width: 100%">
            <el-option label="大于 (GT)" value="GT" />
            <el-option label="小于 (LT)" value="LT" />
            <el-option label="等于 (EQ)" value="EQ" />
          </el-select>
        </el-form-item>
        <el-form-item label="阈值">
          <el-input-number v-model="ruleForm.threshold" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="告警级别">
          <el-select v-model="ruleForm.severity" style="width: 100%">
            <el-option label="INFO" value="INFO" />
            <el-option label="WARNING" value="WARNING" />
            <el-option label="CRITICAL" value="CRITICAL" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleVisible = false">取消</el-button>
        <el-button type="primary" @click="onCreateRule">保存</el-button>
      </template>
    </el-dialog>
  </el-tabs>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const activeTab = ref('records')
const loading = ref(false)
const records = ref<any[]>([])
const rules = ref<any[]>([])
const ruleVisible = ref(false)
const ruleForm = reactive({ ruleName: '', metric: 'temperature', operator: 'GT', threshold: 30, severity: 'WARNING' })

async function loadData() {
  loading.value = true
  try {
    const [recPage, rulePage]: any = await Promise.all([
      http.get('/alerts/records', { params: { pageNum: 1, pageSize: 50 } }),
      http.get('/alerts/rules', { params: { pageNum: 1, pageSize: 50 } }),
    ])
    records.value = recPage.records || []
    rules.value = rulePage.records || []
  } finally {
    loading.value = false
  }
}

async function onAck(id: number) {
  await http.post(`/alerts/records/${id}/ack`)
  ElMessage.success('已确认')
  loadData()
}

async function onResolve(id: number) {
  await http.post(`/alerts/records/${id}/resolve`)
  ElMessage.success('已恢复')
  loadData()
}

async function onCreateRule() {
  await http.post('/alerts/rules', ruleForm)
  ElMessage.success('规则创建成功')
  ruleVisible.value = false
  ruleForm.ruleName = ''
  loadData()
}

async function toggleRule(id: number, enabled: number) {
  await http.patch(`/alerts/rules/${id}/enabled`, null, { params: { enabled } })
  loadData()
}

async function deleteRule(id: number) {
  await http.delete(`/alerts/rules/${id}`)
  loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
