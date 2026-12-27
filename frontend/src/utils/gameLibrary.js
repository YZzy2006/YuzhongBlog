export function safeGameUrl(value, relative = false) {
  if (typeof value !== 'string' || !value.trim() || /[\x00-\x1f\x7f\\]/.test(value)) return null
  const text = value.trim()
  if (relative && text.startsWith('/') && !text.startsWith('//')) return text
  try { const url = new URL(text); return ['https:', 'http:'].includes(url.protocol) && !url.username && !url.password ? url.href : null } catch { return null }
}
export function gameHours(minutes, locale = 'zh-CN') {
  if (typeof minutes !== 'number' || !Number.isFinite(minutes) || minutes < 0) return null
  return new Intl.NumberFormat(locale, { maximumFractionDigits: 1 }).format(minutes / 60)
}
export const gameStatuses = ['PLAYING', 'COMPLETED', 'WISHLIST', 'PAUSED']
export function gameRequest(row, extra = {}) {
  return { displayName: row.displayNameOverride || '', coverUrl: row.coverUrlOverride || '', platform: row.platform || '', linkUrl: row.linkUrl || '', note: row.note || '', status: row.status || '', visible: row.visible, sortOrder: row.sortOrder || 0, steamAppId: row.steamAppId || null, keepWhenMissing: row.keepWhenMissing || false, ...extra }
}
