<script setup>
import { inject, onActivated, onBeforeUnmount, onDeactivated, onMounted, ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { createPond } from '../utils/rainPond'

const { t } = useI18n()
const props = defineProps({ code: Number })
const night = inject('journalNight', ref(false))
const golden = ref(false)
let messageTimer
const canvas = ref(null)
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
const paused = ref(reduced.matches)
const played = ref(false)
let pond, observer, visible = false, active = true, frame, last = 0

function animate(now) {
  if (!last || now-last >= 39) {
    pond.draw(last ? Math.min((now-last)/1000,.08) : 0)
    last = now
  }
  frame = requestAnimationFrame(animate)
}
function sync() {
  cancelAnimationFrame(frame)
  last = 0
  if (pond && active && visible && !document.hidden && !paused.value) frame = requestAnimationFrame(animate)
}
function motionChanged() { paused.value = reduced.matches; sync() }
function toggle() { paused.value = !paused.value; sync() }
function weatherChanged() {
  pond?.setWeather(props.code, night.value)
  if (active) pond?.draw(0)
}
watch([() => props.code, night], weatherChanged)
function feed(event) {
  const box = canvas.value.getBoundingClientRect()
  const key = event.detail===0
  const x = key ? .5 : (event.clientX-box.left)/box.width
  const y = key ? .48 : (event.clientY-box.top)/box.height
  played.value = true
  if (pond.feed(x,y,paused.value)) {
    golden.value = true
    messageTimer = setTimeout(() => { golden.value = false }, 3800)
  }
  if (paused.value) pond.draw(0)
}
onMounted(()=>{
  pond = createPond(canvas.value)
  weatherChanged()
  observer = new IntersectionObserver(([entry])=>{ visible = entry.isIntersecting; sync() })
  observer.observe(canvas.value)
  document.addEventListener('visibilitychange',sync)
  reduced.addEventListener('change',motionChanged)
})
onActivated(()=>{ active = true; if(paused.value) pond.draw(0); sync() })
onDeactivated(()=>{ active = false; sync() })
onBeforeUnmount(()=>{
  clearTimeout(messageTimer)
  active = false
  sync()
  observer?.disconnect()
  document.removeEventListener('visibilitychange',sync)
  reduced.removeEventListener('change',motionChanged)
})
</script>

<template>
  <section class="pond" :aria-label="t('pond.title')">
    <button class="surface" :aria-label="t('pond.feed')" @click="feed">
      <canvas ref="canvas" width="720" height="600" aria-hidden="true"></canvas>
      <span class="hint" v-if="!played">{{ t('pond.hint') }}</span>
    </button>
    <span role="status" :class="{ prize: golden }">{{ golden ? t('pond.golden') : '' }}</span>
    <button class="pause" :aria-label="t(paused?'pond.play':'pond.pause')" @click="toggle">
      <svg viewBox="0 0 24 24"><path :d="paused?'M7 4 20 12 7 20Z':'M6 5h4v14H6zM14 5h4v14h-4z'"/></svg>
    </button>
  </section>
</template>

<style scoped>
.pond { position:relative; isolation:isolate; overflow:hidden; border-radius:22px; background:#083940; box-shadow:var(--lift) }
button { display:block; border:0; background:none; padding:0; color:white; cursor:pointer }
button:focus-visible { outline:3px solid #ffe9ae; outline-offset:-4px }
.surface,canvas { width:100%; border-radius:inherit; display:block }
.surface { touch-action:pan-y pinch-zoom; -webkit-tap-highlight-color:transparent }
.hint,.pause,.prize { position:absolute; background:#082f39cc; border:1px solid #e5fff63d; border-radius:30px }
.hint,.prize { bottom:14px; left:50%; transform:translateX(-50%); padding:6px 13px; font-size:12px; white-space:nowrap; pointer-events:none }
.prize { color:#ffedac; background:#352215de; border-color:#ffd56fa1 }
.pause { top:12px; right:12px; width:34px; height:34px; display:grid; place-items:center }
.pause:hover { background:#0a2532 }
.pause svg { width:15px; fill:currentColor }
@media(min-width:550px) and (max-width:900px){ .pond { width:100%; max-width:520px; align-self:center } }
</style>
