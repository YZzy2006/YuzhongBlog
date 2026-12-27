<template>
  <button type="button" class="story-back focus-toggle" :aria-pressed="active" @click="active=!active">
    <svg width="16" height="16" viewBox="0 0 20 20" fill="none" stroke="currentColor" stroke-width="1.7" aria-hidden="true">
      <path :d="active?'M6 1V6H1M14 1V6H19M6 19V14H1M14 19V14H19':'M7 2H2V7M13 2H18V7M7 18H2V13M13 18H18V13'"/>
    </svg>
    {{ $t(active?'gallery.exit':'gallery.focus') }}
  </button>
</template>
<script setup>
import { ref, watch, onUnmounted } from 'vue'
const active = ref(false)
function onKey(e) {
  if (e.key==='Escape' && ![...document.querySelectorAll('[aria-modal=true],dialog[open]')].some(el => el.getClientRects().length)) active.value=false
}
watch(active, value => {
  document.body.classList.toggle('focus-reading', value)
  if (value) window.addEventListener('keydown',onKey)
  else window.removeEventListener('keydown',onKey)
})
onUnmounted(() => {
  document.body.classList.remove('focus-reading')
  window.removeEventListener('keydown',onKey)
})
</script>
