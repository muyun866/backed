<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-select v-model="query.status" placeholder="预约状态" clearable style="width: 130px">
        <el-option v-for="(v, k) in STATUS_MAP" :key="k" :label="v.label" :value="Number(k)" />
      </el-select>
      <el-select v-model="query.roomId" placeholder="会议室" clearable style="width: 180px">
        <el-option
          v-for="r in rooms"
          :key="r.id"
          :label="`${r.roomNo} · ${r.roomName}`"
          :value="r.id"
        />
      </el-select>
      <el-checkbox v-model="query.includeFinished" label="包含已结束" />
      <el-date-picker
        v-model="query.startTimeFrom"
        type="datetime"
        value-format="YYYY-MM-DD HH:mm:ss"
        format="YYYY-MM-DD HH:mm"
        placeholder="开始时间下界"
        style="width: 210px"
      />
      <el-date-picker
        v-model="query.startTimeTo"
        type="datetime"
        value-format="YYYY-MM-DD HH:mm:ss"
        format="YYYY-MM-DD HH:mm"
        placeholder="开始时间上界"
        style="width: 210px"
      />
      <el-button type="primary" @click="load">查询</el-button>
      <el-button @click="reset">重置</el-button>
    </div>

    <div class="table-toolbar">
      <span class="title">我的预约</span>
      <el-button type="primary" @click="$emit('go-rooms')">
        <el-icon><Plus /></el-icon>
        <span>新建预约</span>
      </el-button>
    </div>

    <BookingTable :data="bookings" :loading="loading">
      <template #actions="{ row }">
        <el-button
          v-if="(row.status === 0 || row.status === 1) && !row.finished"
          link
          type="danger"
          size="small"
          @click="cancel(row)"
        >
          取消预约
        </el-button>
        <span v-else class="muted">—</span>
      </template>
    </BookingTable>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi, roomApi } from '../api'
import { STATUS_MAP } from '../utils/common'
import BookingTable from './BookingTable.vue'

const props = defineProps({ employeeId: { type: [Number, String], required: true } })
defineEmits(['go-rooms'])

const query = reactive({
  status: '',
  roomId: '',
  includeFinished: false,
  startTimeFrom: '',
  startTimeTo: ''
})
const bookings = ref([])
const rooms = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await bookingApi.mine({ employeeId: Number(props.employeeId), ...query })
    bookings.value = res.data || []
  } catch {
    bookings.value = []
  } finally {
    loading.value = false
  }
}

function reset() {
  query.status = ''
  query.roomId = ''
  query.includeFinished = false
  query.startTimeFrom = ''
  query.startTimeTo = ''
  load()
}

async function cancel(row) {
  try {
    await ElMessageBox.confirm(
      `确认取消预约 #${row.id}（${row.roomNo} ${row.startTime} ~ ${row.endTime}）吗？`,
      '取消预约',
      { type: 'warning', confirmButtonText: '确认取消', cancelButtonText: '返回' }
    )
  } catch {
    return
  }
  try {
    await bookingApi.cancel(row.id, Number(props.employeeId))
    ElMessage.success('已取消预约')
    load()
  } catch {
    // 错误提示已在请求拦截器中统一处理
  }
}

async function loadRooms() {
  try {
    const res = await roomApi.list()
    rooms.value = res.data || []
  } catch {
    rooms.value = []
  }
}

loadRooms()
load()
</script>
