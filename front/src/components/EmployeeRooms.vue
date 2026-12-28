<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-input-number v-model="query.minCapacity" :min="1" :step="1" :precision="0" controls-position="right" placeholder="最小容量" style="width: 150px" />
      <el-input v-model="query.location" placeholder="位置包含" clearable />
      <el-select v-model="query.needApproval" placeholder="审批要求" clearable style="width: 140px">
        <el-option label="免审批" :value="false" />
        <el-option label="需审批" :value="true" />
      </el-select>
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
      <span class="muted">选择空闲时段可筛选该时段未被占用的会议室</span>
    </div>

    <div class="table-toolbar">
      <span class="title">可用会议室</span>
      <el-button type="primary" @click="openCreate()">
        <el-icon><Plus /></el-icon>
        <span>提交预约</span>
      </el-button>
    </div>

    <el-table :data="rooms" v-loading="loading" border stripe size="small">
      <el-table-column prop="id" label="编号" width="70" />
      <el-table-column prop="roomNo" label="门牌号" width="110" />
      <el-table-column prop="roomName" label="名称" min-width="140" />
      <el-table-column prop="location" label="位置" min-width="130" />
      <el-table-column prop="capacity" label="容量" width="80" align="center" />
      <el-table-column label="审批" width="90" align="center">
        <template #default="{ row }">
          <el-tag :type="row.needApproval ? 'warning' : 'success'" size="small" effect="plain">
            {{ row.needApproval ? '需审批' : '免审批' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip>
        <template #default="{ row }">{{ row.remark || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" size="small" @click="openSchedule(row)">查看日程</el-button>
          <el-button link type="primary" size="small" @click="openCreate(row.id)">预约</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="没有符合条件的会议室" :image-size="70" />
      </template>
    </el-table>

    <ScheduleDialog v-model="scheduleVisible" :room-id="scheduleRoom.id" :room-name="scheduleRoom.roomName" />
    <BookingCreateDialog
      v-model="createVisible"
      :employee-id="employeeId"
      :preset-room-id="presetRoomId"
      @success="onBooked"
    />
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { roomApi } from '../api'
import ScheduleDialog from './ScheduleDialog.vue'
import BookingCreateDialog from './BookingCreateDialog.vue'

const props = defineProps({ employeeId: { type: [Number, String], required: true } })

const query = reactive({ minCapacity: '', location: '', needApproval: '' })
const freeRange = ref(null)
const rooms = ref([])
const loading = ref(false)
const scheduleVisible = ref(false)
const scheduleRoom = ref({})
const createVisible = ref(false)
const presetRoomId = ref(null)

async function load() {
  const params = {
    minCapacity: query.minCapacity !== '' && query.minCapacity != null ? Number(query.minCapacity) : undefined,
    location: query.location?.trim() || undefined,
    needApproval: query.needApproval === '' ? undefined : query.needApproval
  }
  if (freeRange.value && freeRange.value.length === 2) {
    params.startTime = freeRange.value[0]
    params.endTime = freeRange.value[1]
  }
  loading.value = true
  try {
    const res = await roomApi.list(params)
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
  freeRange.value = null
  load()
}

function openSchedule(room) {
  scheduleRoom.value = room
  scheduleVisible.value = true
}

function openCreate(roomId = null) {
  presetRoomId.value = roomId
  createVisible.value = true
}

function onBooked(data) {
  ElMessage.success(`预约提交成功，状态：${data?.statusDesc || '已提交'}`)
  load()
}

load()
</script>
