<script setup>
import { onMounted, onBeforeUnmount, ref } from 'vue'

const paused = ref(document.hidden)
function visibility() { paused.value = document.hidden }
onMounted(() => document.addEventListener('visibilitychange', visibility))
onBeforeUnmount(() => document.removeEventListener('visibilitychange', visibility))

// One initial distribution. Both wind and tumbling run as compositor transforms.
const petals = Array.from({length: 30}, (_, i) => {
  const depth = Math.random()
  const seconds = 19 - depth * 9
  return {
    left: ((i * 37) % 103 - 5) + '%',
    top: '-32px',
    '--size': (7 + depth * 12).toFixed(1) + 'px',
    '--breeze': (4 + Math.random() * 7).toFixed(2) + 's',
    '--fall': seconds.toFixed(2) + 's',
    '--offset': (-seconds * Math.random()).toFixed(2) + 's',
    '--drift': (3 + Math.random() * 14).toFixed(1) + 'vw',
    '--alpha': (.42 + depth * .47).toFixed(2)
  }
})
</script>

<template>
  <div class="petals" :class="{ paused }" aria-hidden="true">
    <i v-for="(style, i) in petals" :key="i" :style="style"></i>
  </div>
</template>

<style scoped>
.petals { position:fixed; inset:0; overflow:hidden; pointer-events:none; z-index:4; contain:strict }
i {
  position:absolute; width:var(--size); aspect-ratio:11/13;
  animation:fall var(--fall) linear var(--offset) infinite;
}
i::before {
  content:''; position:absolute; inset:0;
  background:url('../assets/sakura.svg') center / contain no-repeat;
  animation:tumble var(--breeze) ease-in-out var(--offset) infinite alternate;
}
i:nth-child(3n)::before { animation-direction:alternate-reverse }
.paused i, .paused i::before { animation-play-state:paused }
@keyframes fall {
  0% { transform:translate(0,0); opacity:0 }
  10%,86% { opacity:var(--alpha) }
  100% { transform:translate(var(--drift),calc(100dvh + 70px)); opacity:0 }
}
@keyframes tumble {
  0% { transform:translateX(-22px) rotate(-50deg) scaleX(.9) }
  26% { transform:translateX(9px) rotate(37deg) scaleX(.27) }
  56% { transform:translateX(30px) rotate(129deg) scaleX(.97) }
  79% { transform:translateX(17px) rotate(198deg) scaleX(.33) }
  100% { transform:translateX(-13px) rotate(256deg) scaleX(.85) }
}
@media(max-width:1000px) { i:nth-child(n+19) { display:none } }
@media(max-width:600px) { i:nth-child(n+10) { display:none } }
@media(prefers-reduced-motion:reduce), (forced-colors:active), print { .petals { display:none } }
</style>
