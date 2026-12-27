<script setup>
// Render progress in its own effect so a clock tick never reconciles the lyrics or queue.
import { computed } from 'vue'
import { useMusicSeek } from '../composables/useMusicSeek'
const { percent, time, seekEvents } = useMusicSeek()
const seekStyle = computed(() => ({
  background: `linear-gradient(to right, #ffdbac ${percent.value}%, #ffffff38 0)`
}))
</script>
<template>
  <slot v-bind="{ percent, time, seekEvents, seekStyle }" />
</template>
