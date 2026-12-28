<template>
  <LoginView v-if="!session" @logged-in="onLoggedIn" />

  <el-container v-else class="app-shell">
    <el-header class="app-header">
      <div class="brand">
        <el-icon :size="22"><Calendar /></el-icon>
        <span>会议室预约与审批系统</span>
      </div>
      <div class="header-right">
        <el-tag :type="session.role === 'manager' ? 'warning' : 'primary'" effect="light" round>
          {{ session.role === 'manager' ? '管理员' : '员工' }} · {{ identityLabel }}
        </el-tag>
        <el-button size="small" text bg @click="logout">
          <el-icon><SwitchButton /></el-icon>
          <span>切换身份</span>
        </el-button>
      </div>
    </el-header>

    <el-container class="app-body">
      <el-aside width="210px" class="app-aside">
        <el-menu :default-active="activeMenu" @select="activeMenu = $event" class="side-menu">
          <template v-if="session.role === 'employee'">
            <el-menu-item index="employee-rooms">
              <el-icon><OfficeBuilding /></el-icon>
              <span>可用会议室</span>
            </el-menu-item>
            <el-menu-item index="employee-bookings">
              <el-icon><Tickets /></el-icon>
              <span>我的预约</span>
            </el-menu-item>
          </template>
          <template v-else>
            <el-menu-item index="manager-rooms">
              <el-icon><OfficeBuilding /></el-icon>
              <span>会议室管理</span>
            </el-menu-item>
            <el-menu-item index="manager-pending">
              <el-icon><Bell /></el-icon>
              <span>待审批预约</span>
            </el-menu-item>
            <el-menu-item index="manager-bookings">
              <el-icon><Document /></el-icon>
              <span>全部预约</span>
            </el-menu-item>
          </template>
        </el-menu>
      </el-aside>

      <el-main class="app-main">
        <EmployeeRooms
          v-if="activeMenu === 'employee-rooms'"
          :employee-id="session.id"
        />
        <EmployeeBookings
          v-else-if="activeMenu === 'employee-bookings'"
          :employee-id="session.id"
          @go-rooms="activeMenu = 'employee-rooms'"
        />
        <ManagerRooms
          v-else-if="activeMenu === 'manager-rooms'"
          :manager-id="session.id"
        />
        <ManagerPending
          v-else-if="activeMenu === 'manager-pending'"
          :manager-id="session.id"
        />
        <ManagerBookings
          v-else-if="activeMenu === 'manager-bookings'"
          :manager-id="session.id"
        />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import LoginView from './components/LoginView.vue'
import EmployeeRooms from './components/EmployeeRooms.vue'
import EmployeeBookings from './components/EmployeeBookings.vue'
import ManagerRooms from './components/ManagerRooms.vue'
import ManagerPending from './components/ManagerPending.vue'
import ManagerBookings from './components/ManagerBookings.vue'

const SESSION_KEY = 'meeting_booking_session'

function loadSession() {
  try {
    const raw = sessionStorage.getItem(SESSION_KEY)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

const session = ref(loadSession())
const activeMenu = ref(
  session.value?.role === 'manager' ? 'manager-rooms' : 'employee-rooms'
)

const DEMO_NAMES = {
  'employee:1': '张三 (E1001)',
  'employee:2': '李四 (E1002)',
  'manager:1': '王管理员 (M1001)'
}

const identityLabel = computed(() => {
  if (!session.value) return ''
  return DEMO_NAMES[`${session.value.role}:${session.value.id}`] || `编号 ${session.value.id}`
})

function onLoggedIn(payload) {
  session.value = payload
  sessionStorage.setItem(SESSION_KEY, JSON.stringify(payload))
  activeMenu.value = payload.role === 'manager' ? 'manager-rooms' : 'employee-rooms'
}

function logout() {
  session.value = null
  sessionStorage.removeItem(SESSION_KEY)
}
</script>

<style scoped>
.app-shell {
  height: 100%;
}

.app-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid #e6e8eb;
  padding: 0 24px;
  height: 60px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 17px;
  font-weight: 600;
  color: #1f2d3d;
}

.brand :deep(.el-icon) {
  color: #409eff;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.app-body {
  height: calc(100% - 60px);
}

.app-aside {
  background: #fff;
  border-right: 1px solid #e6e8eb;
}

.side-menu {
  border-right: none;
  height: 100%;
  padding-top: 10px;
}

.app-main {
  padding: 20px 24px;
  overflow: auto;
}
</style>
