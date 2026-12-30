export function greeting(hour: number) {
  if (hour < 5) return '夜深了'
  if (hour < 11) return '早上好'
  if (hour < 14) return '中午好'
  if (hour < 18) return '下午好'
  return '晚上好'
}

export function monthDays(year: number, month: number) {
  // 月份沿用 Date 的零基编号，周一为每周的第一天。
  const offset = (new Date(year, month, 1).getDay() + 6) % 7
  const days = new Date(year, month + 1, 0).getDate()
  return Array.from({ length: offset + days }, (_, i) => i < offset ? null : i - offset + 1)
}
