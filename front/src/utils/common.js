export const STATUS_MAP = {
  0: { label: '待审批', type: 'warning' },
  1: { label: '已通过', type: 'success' },
  2: { label: '已拒绝', type: 'danger' },
  3: { label: '已取消', type: 'info' }
}

export const ROOM_STATUS_MAP = {
  0: { label: '停用', type: 'info' },
  1: { label: '启用', type: 'success' }
}

export function pad(n) {
  return String(n).padStart(2, '0')
}

/** 格式化为后端要求的 yyyy-MM-dd HH:mm:ss */
export function formatDateTime(date) {
  if (!date) return ''
  const d = date instanceof Date ? date : new Date(date)
  if (Number.isNaN(d.getTime())) return ''
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

/** 格式化为 yyyy-MM-dd */
export function formatDate(date) {
  if (!date) return ''
  const d = date instanceof Date ? date : new Date(date)
  if (Number.isNaN(d.getTime())) return ''
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`
}

/** 取当前时间，秒归零，用于预约时间选择器默认值 */
export function nowRounded() {
  const d = new Date()
  d.setSeconds(0, 0)
  return d
}

/** 当前时间加 n 小时 */
export function hoursLater(n) {
  const d = nowRounded()
  d.setHours(d.getHours() + n)
  return d
}

/** 把后端 "yyyy-MM-dd HH:mm:ss" 转为 Date 对象（兼容 Safari） */
export function parseDateTime(str) {
  if (!str) return null
  return new Date(str.replace(/-/g, '/'))
}
