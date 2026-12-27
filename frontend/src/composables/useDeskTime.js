import { ref, computed, onActivated, onBeforeUnmount, onDeactivated, onMounted } from 'vue'

const hms = seconds => [Math.floor(seconds/3600), Math.floor(seconds/60)%60, seconds%60]
  .map(n => String(n).padStart(2,'0')).join(':')

export function useDeskTime(locale) {
  const now = ref(Date.now())
  const boot = ref(null)
  const formatter = computed(() => new Intl.DateTimeFormat(locale.value, { month:'short', day:'numeric', weekday:'short' }))
  const date = computed(() => formatter.value.format(now.value))
  const clock = computed(() => {
    const d = new Date(now.value)
    return hms(d.getHours()*3600 + d.getMinutes()*60 + d.getSeconds())
  })
  const uptime = computed(() => {
    if (boot.value === null) return ''
    const seconds = Math.max(0,Math.floor((now.value - boot.value)/1000))
    return Math.floor(seconds/86400) + (locale.value === 'zh-CN' ? '天 ' : 'd ') + hms(seconds%86400)
  })

  let active = false, tick, poll, pending
  async function sync() {
    if (pending) return
    const request = new AbortController()
    pending = request
    const timeout = setTimeout(() => request.abort(), 6500)
    try {
      const response = await fetch('/api/site/uptime', { cache:'no-store', signal:request.signal })
      if (!response.ok) throw new Error()
      const {code, data} = await response.json()
      if (code !== 200 || !Number.isSafeInteger(data) || data < 0) throw new Error()
      now.value = Date.now()
      boot.value = now.value - data * 1000
    } catch {
      if (pending === request) boot.value = null
    } finally {
      clearTimeout(timeout)
      if (pending === request) pending = null
    }
  }
  function refresh() {
    clearInterval(tick)
    clearInterval(poll)
    if (document.hidden || !active) {
      pending?.abort()
      pending = null
      return
    }
    now.value = Date.now()
    tick = setInterval(() => { now.value = Date.now() },1000)
    sync()
    poll = setInterval(sync, 60000)
  }
  function start() {
    if (active) return
    active = true
    document.addEventListener('visibilitychange',refresh)
    refresh()
  }
  function stop() {
    active = false
    document.removeEventListener('visibilitychange',refresh)
    refresh()
  }
  onMounted(start)
  onActivated(start)
  onDeactivated(stop)
  onBeforeUnmount(stop)
  return { date, clock, uptime }
}
