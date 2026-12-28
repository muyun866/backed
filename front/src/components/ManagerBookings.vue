<template>
  <div class="page-card">
    <div class="filter-bar">
      <el-select v-model="query.status" placeholder="预约状态" clearable style="width: 130px">
        <el-option v-for="(v, k) in STATUS_MAP" :key="k" :label="v.label" :value="Number(k)" />
      </el-select>
      <el-input-number v-model="query.employeeId" :min="1" :step="1" :precision="0" controls-position="right" placeholder="员工编号" style="width: 150px" />
      <el-input-number v-model="query.roomId" :min="1" :step="1" :precision="0" controls-position="right" placeholder="会议室编号" style="width: 150px" />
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
      <span class="title">全部预约</span>
      <span class="muted">保留停用／已删除会议室的历史预约</span>
    </div>

    <BookingTable :data="bookings" :loading="loading" :action-width="170">
      <template #actions="{ row }">
        <template v-if="row.status === 0">
          <el-button link type="success" size="small" @click="approve(row)">通过</el-button>
          <el-button link type="danger" size="small" @click="openReject(row)">拒绝</el-button>
        </template>
        <span v-else class="muted">—</span>
      </template>
    </BookingTable>

    <el-dialog v-model="rejectVisible" title="拒绝审批" width="460px">
      <div class="muted" style="margin-bottom: 12px">
        预约 #{{ rejecting?.id }} · {{ rejecting?.roomNo }} · {{ rejecting?.employeeName }} · {{ rejecting?.startTime }}
      </div>
      <el-form label-position="top">
        <el-form-item label="拒绝理由（必填，1～200 字符）">
          <el-input
            v-model="rejectReason"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="如：设备维护、与重要会议冲突"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button @click="rejectVisible = false">取消</el-button>
          <el-button type="danger" :loading="rejectingSubmit" @click="submitReject">确认拒绝</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { bookingApi } from '../api'
import { STATUS_MAP } from '../utils/common'
import BookingTable from './BookingTable.vue'

const props = defineProps({ managerId: { type: [Number, String], required: true } })

const query = reactive({
  status: '',
  employeeId: '',
  roomId: '',
  includeFinished: true,
  startTimeFrom: '',
  startTimeTo: ''
})
const bookings = ref([])
const loading = ref(false)
const rejectVisible = ref(false)
const rejecting = ref(null)
const rejectReason = ref('')
const rejectingSubmit = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await bookingApi.all({ managerId: Number(props.managerId), ...query })
    bookings.value = res.data || []
  } catch {
    bookings.value = []
  } finally {
    loading.value = false
  }
}

function reset() {
  query.status = ''
  query.employeeId = ''
  query.roomId = ''
  query.includeFinished = true
  query.startTimeFrom = ''
  query.startTimeTo = ''
  load()
}

async function approve(row) {
  try {
    await ElMessageBox.confirm(
      `确认通过预约 #${row.id}（${row.employeeName}，${row.roomNo}，${row.startTime}）吗？`,
      '审批通过',
      { type: 'success', confirmButtonText: '确认通过', cancelButtonText: '返回' }
    )
  } catch {
    return
  }
  try {
    await bookingApi.approve(row.id, Number(props.managerId))
    ElMessage.success('已通过审批')
    load()
  } catch {
    // 错误提示已在请求拦截器中统一处理
  }
}

function openReject(row) {
  rejecting.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function submitReject() {
  const reason = rejectReason.value.trim()
  if (!reason || reason.length > 200) {
    ElMessage.warning('请填写 1～200 字符的拒绝理由')
    return
  }
  rejectingSubmit.value = true
  try {
    await bookingApi.reject(rejecting.value.id, Number(props.managerId), reason)
    ElMessage.success('已拒绝审批')
    rejectVisible.value = false
    load()
  } catch {
    // 错误提示已在请求拦截器中统一处理
  } finally {
    rejectingSubmit.value = false
  }
}

load()
</script>
