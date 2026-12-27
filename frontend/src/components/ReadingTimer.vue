<template>
  <button v-if="!idle && !done" type="button" class="reading-timer" :title="$t('desk.' + action)"
    :aria-label="$t('desk.' + action) + ' ' + time" @click="toggle" @keydown.space.stop>
    <svg viewBox="0 0 16 16" width="11" height="11" fill="currentColor" aria-hidden="true">
      <path :d="running?'M3 2h4v12H3zM10 2h4v12h-4z':'M3 1 15 8 3 15Z'"/>
    </svg>
    {{ time }}
  </button>
</template>
<script setup>
import { useFocusClock } from '../composables/useFocusClock'
const { idle, done, action, time, running, toggle } = useFocusClock()
</script>
<style scoped>
.reading-timer { display:inline-flex; align-items:center; gap:6px; border:1px solid #ffdfab88; border-radius:20px; color:#ffdfab; background:#0a2036de; padding:6px 10px; font:600 14px/1.2 monospace; cursor:pointer }
@media print { .reading-timer { display:none } }
</style>
