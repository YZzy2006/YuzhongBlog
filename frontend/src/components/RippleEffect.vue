<template>
  <div ref="layer" class="click-waves" aria-hidden="true"></div>
</template>

<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const layer = ref(null)
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
function click(event) {
  if (!event.detail || reduced.matches || event.target.closest?.('.pond, input, textarea, [contenteditable=true]')) return
  const root = layer.value
  if (root.children.length >= 5) root.firstChild.remove()
  const wave = document.createElement('i')
  wave.style.left = event.clientX + 'px'
  wave.style.top = event.clientY + 'px'
  root.append(wave)
  wave.addEventListener('animationend', () => wave.remove(), { once: true })
}
onMounted(() => window.addEventListener('click', click))
onBeforeUnmount(() => window.removeEventListener('click', click))
</script>

<style scoped>
.click-waves { position:fixed; inset:0; overflow:hidden; pointer-events:none; z-index:9998 }
.click-waves :deep(i) {
  position:absolute; width:56px; height:56px; margin:-28px; border-radius:50%;
  border:2px solid #89e3ed; box-shadow:0 0 6px #63ced596,inset 0 0 6px #63ced596;
  animation:click-wave .46s ease-out forwards;
}
@keyframes click-wave { from { transform:scale(.14); opacity:.8 } to { transform:scale(1.45); opacity:0 } }
</style>
