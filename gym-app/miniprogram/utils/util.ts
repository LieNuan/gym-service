export const WEEK_LABELS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

export const padZero = (value: number): string => {
  return `${value}`.padStart(2, '0')
}

/** 生成 YYYY-MM-DD */
export const formatDateValue = (date: Date): string => {
  return `${date.getFullYear()}-${padZero(date.getMonth() + 1)}-${padZero(date.getDate())}`
}

/** 后端 LocalDateTime 形如 2026-12-19T10:00:00，手动解析避免 iOS 不认带 T 的字符串 */
export const parseDateTime = (value: string): Date | null => {
  if (!value) {
    return null
  }
  const segments = value.replace('T', ' ').split(' ')
  const datePart = segments[0].split('-')
  const timePart = (segments[1] || '00:00:00').split(':')
  if (datePart.length < 3) {
    return null
  }
  return new Date(
    Number(datePart[0]),
    Number(datePart[1]) - 1,
    Number(datePart[2]),
    Number(timePart[0] || 0),
    Number(timePart[1] || 0),
    Number(timePart[2] || 0)
  )
}

/** LocalDateTime 只取时分，如 10:00 */
export const formatClock = (value: string): string => {
  const date = parseDateTime(value)
  return date ? `${padZero(date.getHours())}:${padZero(date.getMinutes())}` : ''
}

/** LocalDateTime 转 12/19 周五 */
export const formatDay = (value: string): string => {
  const date = parseDateTime(value)
  if (!date) {
    return ''
  }
  return `${padZero(date.getMonth() + 1)}/${padZero(date.getDate())} ${WEEK_LABELS[date.getDay()]}`
}

/** LocalDateTime 转 12-19 10:00 */
export const formatShortDateTime = (value: string): string => {
  const date = parseDateTime(value)
  if (!date) {
    return ''
  }
  return `${padZero(date.getMonth() + 1)}-${padZero(date.getDate())} ${padZero(date.getHours())}:${padZero(date.getMinutes())}`
}

export const formatTime = (date: Date) => {
  const year = date.getFullYear()
  const month = date.getMonth() + 1
  const day = date.getDate()
  const hour = date.getHours()
  const minute = date.getMinutes()
  const second = date.getSeconds()

  return (
    [year, month, day].map(formatNumber).join('/') +
    ' ' +
    [hour, minute, second].map(formatNumber).join(':')
  )
}

const formatNumber = (n: number) => {
  const s = n.toString()
  return s[1] ? s : '0' + s
}
