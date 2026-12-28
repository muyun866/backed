<template>
  <el-dialog
    :model-value="modelValue"
    @update:model-value="$emit('update:modelValue', $event)"
    :title="editing ? `编辑会议室 #${editing.id}` : '新增会议室'"
    width="540px"
    @open="initForm"
  >
    <el-form ref="formRef" :model="form" :rules="rules" label-width="95px">
      <el-form-item label="管理员编号">
        <el-input :model-value="managerId" disabled />
      </el-form-item>
      <el-form-item label="门牌号" prop="roomNo">
        <el-input v-model="form.roomNo" maxlength="20" show-word-limit placeholder="如 C-101" />
      </el-form-item>
      <el-form-item label="会议室名称" prop="roomName">
        <el-input v-model="form.roomName" maxlength="50" show-word-limit placeholder="如 项目会议室" />
      </el-form-item>
      <el-form-item label="位置" prop="location">
        <el-input v-model="form.location" maxlength="100" show-word-limit placeholder="如 三号楼一层" />
      </el-form-item>
      <el-form-item label="容量" prop="capacity">
        <el-input-number v-model="form.capacity" :min="1" :step="1" :precision="0" style="width: 180px" />
      </el-form-item>
      <el-form-item label="需要审批" prop="needApproval">
        <el-switch v-model="form.needApproval" active-text="需审批" inactive-text="免审批" />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-radio-group v-model="form.status">
          <el-radio :value="1">启用</el-radio>
          <el-radio :value="0">停用</el-radio>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="备注" prop="remark">
        <el-input
          v-model="form.remark"
          type="textarea"
          :rows="2"
          maxlength="200"
          show-word-limit
          placeholder="选填，最多 200 字符"
        />
      </el-form-item>
    </el-form>

    <div class="muted" style="line-height: 1.7">
      提示：修改需提交全部必填字段；存在未结束有效预约时，不能停用、缩容或删除会议室。
    </div>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="$emit('update:modelValue', false)">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { roomApi } from '../api'

const props = defineProps({
  modelValue: Boolean,
  managerId: { type: [Number, String], required: true },
  editing: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'success'])

const formRef = ref()
const submitting = ref(false)
const form = reactive({
  roomNo: '',
  roomName: '',
  location: '',
  capacity: 10,
  needApproval: false,
  status: 1,
  remark: ''
})

const rules = {
  roomNo: [{ required: true, message: '请输入门牌号', trigger: 'blur' }],
  roomName: [{ required: true, message: '请输入会议室名称', trigger: 'blur' }],
  location: [{ required: true, message: '请输入位置', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容量', trigger: 'blur' }]
}

function initForm() {
  formRef.value?.clearValidate()
  const src = props.editing
  form.roomNo = src?.roomNo || ''
  form.roomName = src?.roomName || ''
  form.location = src?.location || ''
  form.capacity = src?.capacity || 10
  form.needApproval = src ? Boolean(src.needApproval) : false
  form.status = src ? src.status : 1
  form.remark = src?.remark || ''
}

async function submit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  const payload = {
    managerId: Number(props.managerId),
    roomNo: form.roomNo.trim(),
    roomName: form.roomName.trim(),
    location: form.location.trim(),
    capacity: Number(form.capacity),
    needApproval: form.needApproval,
    status: Number(form.status),
    remark: form.remark?.trim() || null
  }
  submitting.value = true
  try {
    if (props.editing) {
      await roomApi.update(props.editing.id, payload)
    } else {
      await roomApi.create(payload)
    }
    emit('success')
    emit('update:modelValue', false)
  } catch {
    // 错误提示已在请求拦截器中统一处理
  } finally {
    submitting.value = false
  }
}
</script>
