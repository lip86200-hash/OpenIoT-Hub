<template>
  <el-card>
    <template #header>
      <div class="toolbar">
        <span>产品管理</span>
        <el-button type="primary" @click="dialogVisible = true">新增产品</el-button>
      </div>
    </template>

    <el-table :data="rows" v-loading="loading">
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column prop="productName" label="产品名称" />
      <el-table-column prop="productKey" label="ProductKey" />
      <el-table-column prop="protocolType" label="默认协议" width="120" />
      <el-table-column prop="description" label="描述" show-overflow-tooltip />
      <el-table-column prop="createdAt" label="创建时间" width="180" />
      <el-table-column label="操作" width="100">
        <template #default="{ row }">
          <el-popconfirm title="确认删除该产品？" @confirm="onDelete(row.id)">
            <template #reference>
              <el-button link type="danger">删除</el-button>
            </template>
          </el-popconfirm>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" title="新增产品" width="460px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="产品名称">
          <el-input v-model="form.productName" placeholder="如：SHT30 温湿度节点" />
        </el-form-item>
        <el-form-item label="ProductKey">
          <el-input v-model="form.productKey" placeholder="留空自动生成" />
        </el-form-item>
        <el-form-item label="默认协议">
          <el-select v-model="form.protocolType" style="width: 100%">
            <el-option label="MQTT" value="MQTT" />
            <el-option label="TCP" value="TCP" />
          </el-select>
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="form.description" type="textarea" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="onCreate">创建</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const loading = ref(false)
const rows = ref<any[]>([])
const dialogVisible = ref(false)
const form = reactive({ productName: '', productKey: '', protocolType: 'MQTT', description: '' })

async function loadData() {
  loading.value = true
  try {
    const page: any = await http.get('/products', { params: { pageNum: 1, pageSize: 50 } })
    rows.value = page.records || []
  } finally {
    loading.value = false
  }
}

async function onCreate() {
  await http.post('/products', form)
  ElMessage.success('创建成功')
  dialogVisible.value = false
  form.productName = ''
  form.productKey = ''
  form.description = ''
  loadData()
}

async function onDelete(id: number) {
  await http.delete(`/products/${id}`)
  ElMessage.success('删除成功')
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
