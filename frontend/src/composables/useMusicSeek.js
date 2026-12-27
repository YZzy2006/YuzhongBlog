import { computed, onDeactivated, onScopeDispose, ref, watch } from 'vue'
import { useMusicPlayer } from './useMusicPlayer'

export function useMusicSeek() {
  const { currentSong, currentTime, duration, progress, seek } = useMusicPlayer()
  const draft = ref(null)
  const dragging = computed(() => draft.value != null)
  const percent = computed(() => draft.value ?? progress.value)
  const time = computed(() => draft.value == null ? currentTime.value : duration.value * draft.value / 100)
  let sampleTimer = null

  function cancel() {
    clearTimeout(sampleTimer)
    sampleTimer = null
    draft.value = null
  }

  function preview(event) {
    draft.value = event.target.valueAsNumber
    // Native audio can scrub in place. Reopening an embed on every input
    // would discard its buffer before it has a chance to start.
    if (currentSong.value?.source === 'bilibili' || sampleTimer !== null) return
    sampleTimer = setTimeout(() => {
      sampleTimer = null
      if (draft.value != null && draft.value < 100) seek(draft.value)
    }, 90)
  }

  function commit() {
    const value = draft.value
    cancel()
    if (value != null) seek(value)
  }

  // Range inputs can omit change if the drag returns to its starting point.
  // Clearing draft makes change + pointerup idempotent in either order.
  const seekEvents = { input: preview, change: commit, pointerup: commit, pointercancel: cancel, blur: cancel }
  watch(currentSong, cancel, { flush: 'sync' })
  onDeactivated(cancel)
  onScopeDispose(cancel)
  return { percent, time, dragging, seekEvents, cancel }
}
