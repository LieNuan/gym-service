/** 后端 LocalDateTime 形如 2026-12-19T10:00:00 */

export const formatDateTime = (value?: string | null): string => {
  if (!value) {
    return '-'
  }
  return value.replace('T', ' ').slice(0, 16)
}

export const formatDate = (value?: string | null): string => {
  if (!value) {
    return '-'
  }
  return value.slice(0, 10)
}

/** 只取时分，如 10:00 */
export const formatClock = (value?: string | null): string => {
  if (!value) {
    return ''
  }
  const time = value.includes('T') ? value.split('T')[1] : value
  return time.slice(0, 5)
}

/** 上课时间段，如 10:00 ~ 11:00 */
export const formatTimeRange = (start?: string | null, end?: string | null): string => {
  const startText = formatClock(start)
  const endText = formatClock(end)
  if (!startText) {
    return '-'
  }
  return endText ? `${startText} ~ ${endText}` : startText
}

/** 今天的 YYYY-MM-DD（本地时区） */
export const today = (): string => {
  const now = new Date()
  const month = `${now.getMonth() + 1}`.padStart(2, '0')
  const day = `${now.getDate()}`.padStart(2, '0')
  return `${now.getFullYear()}-${month}-${day}`
}

export const genderText = (gender?: number | null): string => {
  if (gender === 1) return '男'
  if (gender === 2) return '女'
  return '未知'
}
