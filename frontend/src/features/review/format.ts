/** A short interval, as on a rating button: "1m", "10m", "4h", "3d", "2.5mo", "1.2y". */
export function formatInterval(seconds: number): string {
  const minutes = seconds / 60
  const hours = minutes / 60
  const days = hours / 24
  if (minutes < 1) return '<1m'
  if (hours < 1) return `${Math.round(minutes)}m`
  if (days < 1) return `${Math.round(hours)}h`
  if (days < 30) return `${Math.round(days)}d`
  if (days < 365) return `${trimmed(days / 30)}mo`
  return `${trimmed(days / 365)}y`
}

function trimmed(value: number): string {
  return value < 10 ? String(Math.round(value * 10) / 10) : String(Math.round(value))
}

/** When the next card is due, relative to now: "in 5 minutes", "today at 18:30", "tomorrow", "on Tue 10 Mar". */
export function formatNextDue(iso: string, now: Date = new Date()): string {
  const due = new Date(iso)
  const minutes = Math.round((due.getTime() - now.getTime()) / 60_000)
  if (minutes <= 1) return 'now'
  if (minutes < 60) return `in ${minutes} minutes`

  const startOfDay = (date: Date) => new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()
  const dayDifference = Math.round((startOfDay(due) - startOfDay(now)) / 86_400_000)
  if (dayDifference === 0) {
    return `today at ${due.toLocaleTimeString('en-GB', { hour: '2-digit', minute: '2-digit' })}`
  }
  if (dayDifference === 1) return 'tomorrow'
  return `on ${due.toLocaleDateString('en-GB', { weekday: 'short', day: 'numeric', month: 'short' })}`
}
