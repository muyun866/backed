<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <div class="login-icon"><el-icon :size="30"><Calendar /></el-icon></div>
        <h1>会议室预约与审批系统</h1>
        <p>请输入角色与编号进入系统（后端按编号识别身份，不校验密码）</p>
      </div>

      <el-form label-position="top" @submit.prevent="handleLogin">
        <el-form-item label="选择身份">
          <el-radio-group v-model="form.role" class="role-group" size="large">
            <el-radio-button value="employee">员工</el-radio-button>
            <el-radio-button value="manager">管理员</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <el-form-item :label="form.role === 'employee' ? '员工编号' : '管理员编号'">
          <el-input-number
            v-model="form.id"
            :min="1"
            :step="1"
            :precision="0"
            controls-position="right"
            placeholder="请输入正整数编号"
            class="id-input"
            @keyup.enter="handleLogin"
          />
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          class="login-btn"
          :loading="loading"
          @click="handleLogin"
        >
          进入系统
        </el-button>
      </el-form>

      <div class="demo-tip">
        <div class="demo-title">演示账号（init.sql 初始化，以数据库实际编号为准）</div>
        <div class="demo-row" v-if="form.role === 'employee'">
          <span>编号 1：张三（E1001）</span>
          <span>编号 2：李四（E1002）</span>
        </div>
        <div class="demo-row" v-else>
          <span>编号 1：王管理员（M1001）</span>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { bookingApi, roomApi } from '../api'

const emit = defineEmits(['logged-in'])

const form = reactive({ role: 'employee', id: 1 })
const loading = ref(false)

async function handleLogin() {
  if (!Number.isInteger(form.id) || form.id <= 0) {
    ElMessage.warning('请输入大于 0 的整数编号')
    return
  }
  loading.value = true
  try {
    // 借一次真实只读接口校验账号是否存在且正常（1010 = 不存在或冻结）
    if (form.role === 'employee') {
      await bookingApi.mine({ employeeId: form.id })
    } else {
      await roomApi.managerList({ managerId: form.id })
    }
    emit('logged-in', { role: form.role, id: form.id })
  } catch (err) {
    if (err && err.code === 1010) {
      ElMessage.error('账号不存在或已冻结，请检查编号')
    }
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #e8f0fe 0%, #f4f6f9 55%, #e9f7f5 100%);
  padding: 24px;
}

.login-card {
  width: 440px;
  max-width: 100%;
  background: #fff;
  border-radius: 14px;
  padding: 36px 40px 30px;
  box-shadow: 0 12px 36px rgba(31, 45, 61, 0.1);
}

.login-header {
  text-align: center;
  margin-bottom: 28px;
}

.login-icon {
  width: 56px;
  height: 56px;
  margin: 0 auto 14px;
  border-radius: 14px;
  background: #e8f3ff;
  color: #409eff;
  display: flex;
  align-items: center;
  justify-content: center;
}

.login-header h1 {
  margin: 0 0 8px;
  font-size: 21px;
  font-weight: 600;
  color: #1f2d3d;
}

.login-header p {
  margin: 0;
  color: #909399;
  font-size: 13px;
}

.role-group {
  width: 100%;
  display: flex;
}

.role-group :deep(.el-radio-button) {
  flex: 1;
}

.role-group :deep(.el-radio-button__inner) {
  width: 100%;
}

.id-input {
  width: 100%;
}

.login-btn {
  width: 100%;
  margin-top: 6px;
}

.demo-tip {
  margin-top: 24px;
  padding: 12px 14px;
  background: #f7f9fc;
  border-radius: 8px;
  font-size: 12px;
  color: #606266;
}

.demo-title {
  font-weight: 600;
  margin-bottom: 6px;
  color: #909399;
}

.demo-row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  line-height: 1.8;
}
</style>
