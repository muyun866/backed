<template>
  <el-table :data="data" v-loading="loading" border stripe size="small" style="width: 100%">
    <el-table-column prop="id" label="编号" width="70" />
    <el-table-column label="会议室" min-width="150" show-overflow-tooltip>
      <template #default="{ row }">
        {{ row.roomNo }} · {{ row.roomName }}
      </template>
    </el-table-column>
    <el-table-column label="预约人" width="100" show-overflow-tooltip>
      <template #default="{ row }">
        {{ row.employeeName }}
      </template>
    </el-table-column>
    <el-table-column label="起止时间" min-width="220">
      <template #default="{ row }">
        <div>{{ row.startTime }}</div>
        <div class="muted">至 {{ row.endTime }}</div>
      </template>
    </el-table-column>
    <el-table-column prop="attendeeCount" label="人数" width="65" align="center" />
    <el-table-column prop="purpose" label="用途" min-width="130" show-overflow-tooltip />
    <el-table-column label="状态" width="110">
      <template #default="{ row }">
        <el-tag :type="STATUS_MAP[row.status]?.type" size="small" effect="light">
          {{ row.statusDesc || STATUS_MAP[row.status]?.label }}
        </el-tag>
        <div v-if="row.finished" class="muted">已结束</div>
      </template>
    </el-table-column>
    <el-table-column label="审批信息" min-width="150" show-overflow-tooltip>
      <template #default="{ row }">
        <template v-if="row.managerName">
          <div>{{ row.managerName }}</div>
          <div class="muted">{{ row.approvedAt }}</div>
        </template>
        <span v-else class="muted">—</span>
      </template>
    </el-table-column>
    <el-table-column prop="rejectReason" label="拒绝理由" min-width="120" show-overflow-tooltip>
      <template #default="{ row }">
        {{ row.rejectReason || '—' }}
      </template>
    </el-table-column>
    <el-table-column v-if="$slots.actions" label="操作" :width="actionWidth || 180" fixed="right">
      <template #default="{ row }">
        <slot name="actions" :row="row" />
      </template>
    </el-table-column>
    <template #empty>
      <el-empty description="暂无数据" :image-size="70" />
    </template>
  </el-table>
</template>

<script setup>
import { STATUS_MAP } from '../utils/common'

defineProps({
  data: { type: Array, default: () => [] },
  loading: Boolean,
  actionWidth: { type: [Number, String], default: 180 }
})
</script>
