<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    title="提交预约"
    width="560px"
    @open="open"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
      <el-form-item label="会议室" prop="roomId">
        <el-select v-model="form.roomId" placeholder="请选择会议室" style="width: 100%" @change="onRoomChange">
          <el-option
            v-for="r in rooms"
            :key="r.id"
            :label="`${r.roomNo} · ${r.roomName}（容量 ${r.capacity}${r.needApproval ? '，需审批' : '，免审批'}）`"
            :value="r.id"
          />
        </el-select>
      </el-form-item>

      <el-form-item label="开始时间" prop="startTime">
        <el-date-picker
          v-model="form.startTime"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          format="YYYY-MM-DD HH:mm"
          placeholder="选择开始时间"
          style="width: 100%"
          :disabled-date="(d) => d.getTime() < Date.now() - 86400000"
        />
      </el-form-item>

      <el-form-item label="结束时间" prop="endTime">
        <el-date-picker
          v-model="form.endTime"
          type="datetime"
          value-format="YYYY-MM-DD HH:mm:ss"
          format="YYYY-MM-DD HH:mm"
          placeholder="选择结束时间"
          style="width: 100%"
        />
      </el-form-item>

      <el-form-item label="参会人数" prop="attendeeCount">
        <el-input-number
          v-model="form.attendeeCount"
          :min="1"
          :max="selectedRoom ? selectedRoom.capacity : 9999"
          :step="1"
          style="width: 180px"
        />
        <span v-if="selectedRoom" class="muted" style="margin-left: 10px">
          容量上限 {{ selectedRoom.capacity }} 人
        </span>
      </el-form-item>

      <el-form-item label="会议用途" prop="purpose">
        <el-input
          v-model="form.purpose"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="选填，最多 200 字符"
        />
      </el-form-item>
    </el-form>

    <div class="muted" style="line-height: 1.7">
      提示：开始时间不得早于当前时间，结束严格晚于开始；同一会议室或同一员工的时间段不能与待审批／已通过预约重叠。
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="$emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">提交预约</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { bookingApi, roomApi } from '../api'
import { formatDateTime, parseDateTime, nowRounded } from '../utils/common'

const props = defineProps({
  modelValue: Boolean,
  employeeId: { type: [Number, String], required: true },
  presetRoomId: { type: [Number, String], default: null }
})
const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const rooms = ref([])
const submitting = ref(false)
const form = reactive({
  roomId: null,
  startTime: '',
  endTime: '',
  attendeeCount: 1,
  purpose: ''
})

const selectedRoom = computed(() => rooms.value.find((r) => r.id === form.roomId) || null)

const rules = {
  roomId: [{ required: true, message: '请选择会议室', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [
    { required: true, message: '请选择结束时间', trigger: 'change' },
    {
      validator: (_rule, value, callback) => {
        if (value && form.startTime && parseDateTime(value) <= parseDateTime(form.startTime)) {
          callback(new Error('结束时间必须晚于开始时间'))
        } else {
          callback()
        }
      },
      trigger: 'change'
    }
  ],
  attendeeCount: [{ required: true, message: '请输入参会人数', trigger: 'blur' }]
}

async function open() {
  formRef.value?.clearValidate()
  form.roomId = props.presetRoomId || null
  form.attendeeCount = 1
  form.purpose = ''
  const start = nowRounded()
  start.setHours(start.getHours() + 1, 0, 0, 0)
  const end = new Date(start.getTime())
  end.setHours(end.getHours() + 1)
  form.startTime = formatDateTime(start)
  form.endTime = formatDateTime(end)
  try {
    const res = await roomApi.list()
    rooms.value = res.data || []
  } catch {
    rooms.value = []
  }
}

function onRoomChange() {
  if (selectedRoom.value && form.attendeeCount > selectedRoom.value.capacity) {
    form.attendeeCount = selectedRoom.value.capacity
  }
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (parseDateTime(form.startTime) < new Date(Date.now() - 30000)) {
    ElMessage.warning('开始时间不能早于当前时间')
    return
  }
  submitting.value = true
  try {
    const payload = {
      employeeId: Number(props.employeeId),
      roomId: Number(form.roomId),
      startTime: form.startTime,
      endTime: form.endTime,
      attendeeCount: Number(form.attendeeCount),
      purpose: form.purpose?.trim() || null
    }
    const res = await bookingApi.create(payload)
    emit('success', res.data)
    emit('update:modelValue', false)
  } catch {
    // 错误提示已在请求拦截器中统一处理
  } finally {
    submitting.value = false
  }
}
</script>
