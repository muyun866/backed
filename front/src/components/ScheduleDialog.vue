<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    :title="`日程占用 · ${roomName}`"
    width="800px"
    @open="load"
  >
    <div class="filter-bar">
      <span>查询日期</span>
      <el-date-picker
        v-model="date"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="选择日期"
        @change="load"
      />
      <el-button :loading="loading" @click="load">刷新</el-button>
      <span class="muted">仅展示待审批、已通过的预约（半开区间重叠即占用）</span>
    </div>

    <el-table :data="slots" v-loading="loading" border stripe size="small">
      <el-table-column prop="startTime" label="开始时间" width="170" />
      <el-table-column prop="endTime" label="结束时间" width="170" />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="STATUS_MAP[row.status]?.type" size="small">
            {{ STATUS_MAP[row.status]?.label || row.status }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="employeeName" label="预约人" width="110" />
      <el-table-column prop="purpose" label="用途" min-width="140" show-overflow-tooltip />
      <template #empty>
        <el-empty description="当日无占用" :image-size="60" />
      </template>
    </el-table>

    <template #footer>
      <el-button @click="$emit('update:modelValue', false)">关闭</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref } from 'vue'
import { roomApi } from '../api'
import { formatDate, STATUS_MAP } from '../utils/common'

const props = defineProps({
  modelValue: Boolean,
  roomId: { type: [Number, String], default: null },
  roomName: { type: String, default: '' }
})
defineEmits(['update:modelValue'])

const date = ref(formatDate(new Date()))
const slots = ref([])
const loading = ref(false)

async function load() {
  if (!props.roomId || !date.value) return
  loading.value = true
  try {
    const res = await roomApi.schedule(props.roomId, date.value)
    slots.value = res.data?.slots || []
  } catch {
    slots.value = []
  } finally {
    loading.value = false
  }
}
</script>
