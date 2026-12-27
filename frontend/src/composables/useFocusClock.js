import { computed, inject, onBeforeUnmount, onMounted, provide, ref } from 'vue'

const key = Symbol('focusClock')
const storageKey = 'journal.focus.v1'
const minute = 60_000

function restore() {
  try {
    const state = JSON.parse(sessionStorage.getItem(storageKey))
    if (state && state.minutes >= 5 && state.minutes <= 90 && state.minutes % 5 === 0 &&
        Number.isInteger(state.minutes) && Number.isInteger(state.left) && state.left >= 0 &&
        state.left <= state.minutes * minute && Number.isSafeInteger(state.end) &&
        state.end >= 0 && state.end <= Date.now() + state.minutes * minute) return state
  } catch { /* Session storage may be disabled. */ }
  return { minutes:25, left:25 * minute, end:0 }
}

// One clock per public layout. Only its small displays depend on the ticking ref.
export function provideFocusClock(onFinish) {
  const state = restore()
  const minutes = ref(state.minutes)
  const left = ref(state.left)
  const end = ref(state.end)
  const running = computed(() => end.value > 0)
  const done = computed(() => left.value === 0)
  const idle = computed(() => !running.value && left.value === minutes.value * minute)
  const seconds = computed(() => Math.ceil(left.value / 1000))
  const time = computed(() => [Math.floor(seconds.value / 60), seconds.value % 60]
    .map(n => String(n).padStart(2, '0')).join(':'))
  const action = computed(() => running.value ? 'pause' : done.value ? 'again' : idle.value ? 'start' : 'resume')
  let timer

  function save() {
    try {
      sessionStorage.setItem(storageKey, JSON.stringify({ minutes:minutes.value, left:left.value, end:end.value }))
    } catch { /* In-memory timing still works. */ }
  }
  function tick() {
    clearTimeout(timer)
    if (!running.value || document.hidden) return
    left.value = Math.min(minutes.value * minute, Math.max(0, end.value - Date.now()))
    if (done.value) {
      end.value = 0
      save()
      onFinish(minutes.value)
    } else {
      timer = setTimeout(tick, left.value % 1000 || 1000)
    }
  }
  function reset() {
    clearTimeout(timer)
    end.value = 0
    left.value = minutes.value * minute
    save()
  }
  function adjust(delta) {
    if (!idle.value && !done.value) return
    minutes.value = Math.min(90, Math.max(5, minutes.value + delta))
    reset()
  }
  function toggle() {
    if (running.value) {
      tick()
      clearTimeout(timer)
      end.value = 0
    } else {
      if (done.value) left.value = minutes.value * minute
      end.value = Date.now() + left.value
      tick()
    }
    save()
  }
  onMounted(() => {
    document.addEventListener('visibilitychange', tick)
    tick()
  })
  onBeforeUnmount(() => {
    clearTimeout(timer)
    document.removeEventListener('visibilitychange', tick)
  })
  provide(key, { minutes, seconds, time, idle, done, running, action, adjust, toggle, reset })
}

export function useFocusClock() {
  return inject(key)
}
