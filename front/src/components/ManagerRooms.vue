<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-input-number v-model="query.minCapacity" :min="1" :step="1" :precision="0" controls-position="right" placeholder="最小容量" style="width: 150px" />
      <el-input v-model="query.location" placeholder="位置包含" clearable />
      <el-select v-model="query.needApproval" placeholder="审批要求" clearable style="width: 140px">
        <el-option label="免审批" :value="false" />
        <el-option label="需审批" :value="true" />
      </el-select>
      <el-checkbox v-model="includeDisabled" label="包含停用" />
      <el-date-picker
        v-model="freeRange"
        type="datetimerange"
        value-format="YYYY-MM-DD HH:mm:ss"
        format="YYYY-MM-DD HH:mm"
        range-separator="至"
        start-placeholder="空闲开始"
        end-placeholder="空闲结束"
        style="width: 380px"
      />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-toolbar">
      <span class="title">会议室管理</span>
      <el-button type="primary" @click="openCreate">
        <el-icon><Plus /></el-icon>
        <span>新增会议室</span>
      </el-button>
    </div>

    <el-table :data="rooms" v-loading="loading" border stripe size="small">
      <el-table-column prop="id" label="编号" width="70" />
      <el-table-column prop="roomNo" label="门牌号" width="105" />
      <el-table-column prop="roomName" label="名称" min-width="130" />
      <el-table-column prop="location" label="位置" min-width="120" />
      <el-table-column prop="capacity" label="容量" width="75" align="center" />
      <el-table-column label="审批" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.needApproval ? 'warning' : 'success'" size="small" effect="plain">
            {{ row.needApproval ? '需审批' : '免审批' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="85" align="center">
        <template #default="{ row }">
          <el-tag :type="ROOM_STATUS_MAP[row.status]?.type" size="small">
            {{ ROOM_STATUS_MAP[row.status]?.label }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="160" show-overflow-tooltip>
        <template #default="{ row }">{{ row.remark || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="260" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
          <el-button link type="primary" size="small" @click="openSchedule(row)">日程</el-button>
          <el-button link :type="row.status === 1 ? 'warning' : 'success'" size="small" @click="toggleStatus(row)">
            {{ row.status === 1 ? '停用' : '启用' }}
          </el-button>
          <el-button link type="danger" size="small" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="没有符合条件的会议室" :image-size="70" />
      </template>
    </el-table>

    <RoomFormDialog
      v-model="formVisible"
      :manager-id="managerId"
      :editing="editingRoom"
      @success="onSaved"
    />
    <ScheduleDialog v-model="scheduleVisible" :room-id="scheduleRoom.id" :room-name="scheduleRoom.roomName" />
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roomApi } from '../api'
import { ROOM_STATUS_MAP } from '../utils/common'
import RoomFormDialog from './RoomFormDialog.vue'
import ScheduleDialog from './ScheduleDialog.vue'

const props = defineProps({ managerId: { type: [Number, String], required: true } })

const query = reactive({ minCapacity: '', location: '', needApproval: '' })
const includeDisabled = ref(false)
const freeRange = ref(null)
const rooms = ref([])
const loading = ref(false)
const formVisible = ref(false)
const editingRoom = ref(null)
const scheduleVisible = ref(false)
const scheduleRoom = ref({})

async function load() {
  const params = {
    managerId: Number(props.managerId),
    includeDisabled: includeDisabled.value,
    minCapacity: query.minCapacity != null ? Number(query.minCapacity) : undefined,
    location: query.location?.trim() || undefined,
    needApproval: query.needApproval === '' ? undefined : query.needApproval
  }
  if (freeRange.value && freeRange.value.length === 2) {
    params.startTime = freeRange.value[0]
    params.endTime = freeRange.value[1]
  }
  loading.value = true
  try {
    const res = await roomApi.managerList(params)
    rooms.value = res.data || []
  } catch {
    rooms.value = []
  } finally {
    loading.value = false
  }
}

function reset() {
  query.minCapacity = ''
  query.location = ''
  query.needApproval = ''
  includeDisabled.value = false
  freeRange.value = null
  load()
}

function openCreate() {
  editingRoom.value = null
  formVisible.value = true
}

function openEdit(row) {
  editingRoom.value = { ...row }
  formVisible.value = true
}

function openSchedule(row) {
  scheduleRoom.value = row
  scheduleVisible.value = true
}

function onSaved() {
  ElMessage.success(editingRoom.value ? '会议室已更新' : '会议室已新增')
  load()
}

async function toggleStatus(row) {
  const next = row.status === 1 ? 0 : 1
  try {
    await ElMessageBox.confirm(
      `确认${next === 1 ? '启用' : '停用'}会议室「${row.roomName}」吗？`,
      next === 1 ? '启用会议室' : '停用会议室',
      { type: 'warning', confirmButtonText: '确认', cancelButtonText: '返回' }
    )
  } catch {
    return
  }
  try {
    await roomApi.update(row.id, {
      managerId: Number(props.managerId),
      roomNo: row.roomNo,
      roomName: row.roomName,
      location: row.location,
      capacity: row.capacity,
      needApproval: row.needApproval,
      status: next,
      remark: row.remark || null
    })
    ElMessage.success(next === 1 ? '已启用' : '已停用')
    load()
  } catch {
    // 错误提示已在请求拦截器中统一处理
  }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `确认删除会议室「${row.roomNo} · ${row.roomName}」吗？删除后不可恢复，历史预约仍可查询。`,
      '删除会议室',
      { type: 'error', confirmButtonText: '确认删除', cancelButtonText: '返回' }
    )
  } catch {
    return
  }
  try {
    await roomApi.remove(row.id, Number(props.managerId))
    ElMessage.success('已删除会议室')
    load()
  } catch {
    // 错误提示已在请求拦截器中统一处理
  }
}

load()
</script>
