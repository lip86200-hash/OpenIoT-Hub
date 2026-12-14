<template>
  <el-card>
    <template #header>
      <div class="toolbar">
        <span>设备管理</span>
        <el-button type="primary" @click="openCreate">注册设备</el-button>
      </div>
    </template>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="deviceNum" label="TCP编号(4B)" width="120" />
      <el-table-column prop="deviceName" label="设备名称" />
      <el-table-column prop="deviceKey" label="DeviceKey" />
      <el-table-column prop="protocolType" label="协议" width="80" />
      <el-table-column label="在线状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.onlineStatus === 1 ? 'success' : 'info'">
            {{ row.onlineStatus === 1 ? '在线' : '离线' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="启用状态" width="100">
        <template #default="{ row }">
          <el-switch :model-value="row.status === 1" @change="(val: any) => toggleStatus(row.id, val ? 1 : 0)" />
        </template>
      </el-table-column>
      <el-table-column prop="lastSeen" label="最后活跃" width="175" />
      <el-table-column label="操作" width="210">
        <template #default="{ row }">
          <el-button link type="primary" @click="showGuide(row)">接入指南</el-button>
          <el-button link type="warning" @click="onResetSecret(row.id)">重置密钥</el-button>
          <el-popconfirm title="确认删除该设备？" @confirm="onDelete(row.id)">
            <template #reference>
              <el-button link type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="createVisible" title="注册设备" width="460px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="所属产品">
          <el-select v-model="form.productId" placeholder="请选择产品" style="width: 100%">
            <el-option v-for="p in products" :key="p.id" :label="p.productName" :value="p.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="设备名称">
          <el-input v-model="form.deviceName" placeholder="如：实验室节点01" />
        </el-form-item>
        <el-form-item label="DeviceKey">
          <el-input v-model="form.deviceKey" placeholder="留空自动生成" />
        </el-form-item>
        <el-form-item label="接入协议">
          <el-select v-model="form.protocolType" style="width: 100%">
            <el-option label="MQTT" value="MQTT" />
            <el-option label="TCP" value="TCP" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="onCreate">确认注册</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="secretVisible" title="设备凭据（仅展示一次，请妥善保存）" width="520px">
      <el-descriptions :column="1" border v-if="createdCred">
        <el-descriptions-item label="DeviceKey">{{ createdCred.deviceKey }}</el-descriptions-item>
        <el-descriptions-item label="DeviceSecret">
          <el-text type="danger" tag="b">{{ createdCred.deviceSecret }}</el-text>
        </el-descriptions-item>
        <el-descriptions-item label="TCP DeviceNum (4B)">{{ createdCred.deviceNum }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="guideVisible" title="设备接入参数说明" width="600px">
      <div v-if="currentDevice">
        <p><b>MQTT 上报 Topic：</b><code>iot/{productKey}/{{ currentDevice.deviceKey }}/property/post</code></p>
        <p><b>MQTT 认证用户名：</b><code>{{ currentDevice.deviceKey }}</code>（密码为设备密钥）</p>
        <p><b>TCP 二进制协议端口：</b><code>9001</code>，帧头 <code>AA 55</code>，Device ID 为 <code>{{ currentDevice.deviceNum }}</code>（4 字节大端）</p>
      </div>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const loading = ref(false)
const rows = ref<any[]>([])
const products = ref<any[]>([])
const createVisible = ref(false)
const secretVisible = ref(false)
const guideVisible = ref(false)
const createdCred = ref<any>(null)
const currentDevice = ref<any>(null)
const form = reactive({ productId: undefined as number | undefined, deviceName: '', deviceKey: '', protocolType: 'MQTT' })

async function loadData() {
  loading.value = true
  try {
    const [devPage, prodPage]: any = await Promise.all([
      http.get('/devices', { params: { pageNum: 1, pageSize: 50 } }),
      http.get('/products', { params: { pageNum: 1, pageSize: 100 } }),
    ])
    rows.value = devPage.records || []
    products.value = prodPage.records || []
  } finally {
    loading.value = false
  }
}

function openCreate() {
  if (products.value.length > 0 && !form.productId) {
    form.productId = products.value[0].id
  }
  createVisible.value = true
}

async function onCreate() {
  const res: any = await http.post('/devices', form)
  createVisible.value = false
  createdCred.value = res
  secretVisible.value = true
  form.deviceName = ''
  form.deviceKey = ''
  loadData()
}

async function toggleStatus(id: number, status: number) {
  await http.patch(`/devices/${id}/status`, null, { params: { status } })
  ElMessage.success('状态已更新')
  loadData()
}

async function onResetSecret(id: number) {
  const res: any = await http.post(`/devices/${id}/reset-secret`)
  createdCred.value = res
  secretVisible.value = true
}

async function onDelete(id: number) {
  await http.delete(`/devices/${id}`)
  ElMessage.success('设备已删除')
  loadData()
}

function showGuide(row: any) {
  currentDevice.value = row
  guideVisible.value = true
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
