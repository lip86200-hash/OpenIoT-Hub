<template>
  <el-container style="height: 100vh">
    <el-aside width="220px" class="aside">
      <div class="brand">OpenIoT Hub</div>
      <el-menu :default-active="route.path" router background-color="#001529" text-color="#bfcbd9" active-text-color="#409eff">
        <el-menu-item index="/dashboard"><span>监控大盘</span></el-menu-item>
        <el-menu-item index="/products"><span>产品管理</span></el-menu-item>
        <el-menu-item index="/devices"><span>设备管理</span></el-menu-item>
        <el-menu-item index="/telemetry"><span>历史数据</span></el-menu-item>
        <el-menu-item index="/alerts"><span>告警管理</span></el-menu-item>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div>开源物联网设备接入与管理平台</div>
        <div class="user-bar">
          <span>{{ auth.username }}</span>
          <el-button link type="danger" @click="onLogout">退出</el-button>
        </div>
      </el-header>
      <el-main>
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

function onLogout() {
  auth.logout()
  router.push('/login')
}
</script>

<style scoped>
.aside {
  background-color: #001529;
  color: #fff;
}
.brand {
  height: 60px;
  line-height: 60px;
  text-align: center;
  font-size: 18px;
  font-weight: 700;
  letter-spacing: 0.5px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
}
.header {
  background: #fff;
  border-bottom: 1px solid #ebeef5;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.user-bar {
  display: flex;
  align-items: center;
  gap: 12px;
}
</style>
