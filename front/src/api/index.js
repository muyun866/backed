import axios from 'axios'
import { ElMessage } from 'element-plus'

const request = axios.create({
  baseURL: '',
  timeout: 15000,
  headers: { 'Content-Type': 'application/json;charset=UTF-8' }
})

function notifyError(res) {
  const codeText = res && res.code != null ? `（错误码 ${res.code}）` : ''
  ElMessage.error(`${(res && res.message) || '请求失败'}${codeText}`)
}

request.interceptors.response.use(
  (response) => {
    const res = response.data
    if (res && typeof res.code === 'number' && res.code !== 200) {
      notifyError(res)
      return Promise.reject(res)
    }
    return res
  },
  (error) => {
    // 后端业务失败使用对应 HTTP 状态（400/403/404/409/500），响应体仍为统一 Result
    const data = error.response && error.response.data
    if (data && typeof data.code === 'number') {
      notifyError(data)
      return Promise.reject(data)
    }
    const status = error.response && error.response.status
    if (status) {
      ElMessage.error(`请求失败（HTTP ${status}）`)
    } else if (error.code === 'ECONNABORTED') {
      ElMessage.error('请求超时，请确认后端服务是否已启动')
    } else {
      ElMessage.error('无法连接后端服务，请确认 http://localhost:8080 已启动')
    }
    return Promise.reject(error)
  }
)

/** 剔除空查询参数，避免传给后端触发参数校验错误 */
function cleanParams(params) {
  const out = {}
  Object.keys(params || {}).forEach((key) => {
    const value = params[key]
    if (value !== undefined && value !== null && value !== '') {
      out[key] = value
    }
  })
  return out
}

export const roomApi = {
  // 5. 查询启用会议室及指定时段空闲筛选
  list(params) {
    return request.get('/api/rooms', { params: cleanParams(params) })
  },
  // 4. 管理员查询会议室
  managerList(params) {
    return request.get('/api/manager/rooms', { params: cleanParams(params) })
  },
  // 6. 查询某日占用
  schedule(id, date) {
    return request.get(`/api/rooms/${id}/schedule`, { params: { date } })
  },
  // 1. 管理员新增会议室
  create(data) {
    return request.post('/api/rooms', data)
  },
  // 2. 管理员修改、启用／停用会议室
  update(id, data) {
    return request.put(`/api/rooms/${id}`, data)
  },
  // 3. 管理员软删除会议室
  remove(id, managerId) {
    return request.delete(`/api/rooms/${id}`, { params: { managerId } })
  }
}

export const bookingApi = {
  // 7. 提交预约
  create(data) {
    return request.post('/api/bookings', data)
  },
  // 8. 本人预约查询
  mine(params) {
    return request.get('/api/bookings/mine', { params: cleanParams(params) })
  },
  // 9. 取消本人预约
  cancel(id, employeeId) {
    return request.post(`/api/bookings/${id}/cancel`, { employeeId })
  },
  // 10. 待审批查询
  pending(managerId) {
    return request.get('/api/manager/bookings/pending', { params: { managerId } })
  },
  // 11. 管理员全部预约查询与筛选
  all(params) {
    return request.get('/api/manager/bookings', { params: cleanParams(params) })
  },
  // 12. 审批通过
  approve(id, managerId) {
    return request.post(`/api/bookings/${id}/approve`, { managerId })
  },
  // 13. 审批拒绝
  reject(id, managerId, rejectReason) {
    return request.post(`/api/bookings/${id}/reject`, { managerId, rejectReason })
  }
}
