<template>
  <section id="desk" class="focus-desk" :aria-label="t('desk.title')" @keydown.space.stop>
    <img loading="lazy" :src="desk" width="1056" height="880" alt="" />
    <div class="display" :class="{ live:!focus }">
      <header>
        <span>{{ focus ? t(done ? 'desk.done' : running ? 'desk.running' : !idle ? 'desk.paused' : 'desk.title') : date }}</span>
        <button type="button" class="mode" @click="focus=!focus">
          {{ focus ? t('desk.clock') : running ? time : t('desk.focus') }} ↗
        </button>
      </header>
      <div role="timer" class="clock" :aria-label="digitsText">
        <svg :viewBox="focus?'0 0 126 36':'0 0 199 36'" aria-hidden="true">
          <g v-for="(digit,i) in digitsText" :key="i" :transform="'translate('+[0,29,63,73,102,136,146,175][i]+' 0)'">
            <g v-if="digit===':'" class="colon">
              <circle cy="11" r="2.3"/><circle cy="25" r="2.3"/>
            </g>
            <path v-else v-for="(path,j) in segments" :key="j" :d="path"
              :class="{ dim: !digits[digit].includes(j) }" />
          </g>
        </svg>
      </div>
      <div v-if="!focus" class="uptime">
        <i :class="{ ready:uptime }"></i>{{ t('desk.server') }} <b>{{ uptime || '—' }}</b>
      </div>
      <div v-if="focus && !idle" class="track" aria-hidden="true">
        <div :style="{width: (1-seconds/(minutes*60))*100+'%'}"></div>
      </div>
      <div v-if="focus" class="controls">
        <button v-if="idle || done" :disabled="minutes<=5" :aria-label="t('desk.less')" :title="t('desk.less')" @click="adjust(-5)">−</button>
        <button class="primary" @click="toggle">
          <svg viewBox="0 0 16 16" aria-hidden="true"><path :d="running?'M3 2h4v12H3zM10 2h4v12h-4z':'M3 1 15 8 3 15Z'"/></svg>
          {{ t('desk.' + action) }}
        </button>
        <button v-if="idle || done" :disabled="minutes>=90" :aria-label="t('desk.more')" :title="t('desk.more')" @click="adjust(5)">+</button>
        <button v-else :aria-label="t('desk.reset')" :title="t('desk.reset')" @click="reset">
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" aria-hidden="true"><path d="M3 4v6h6M3 10a9 9 0 1 1 1 7"/></svg>
        </button>
      </div>
    </div>
    <button class="cat" :aria-label="t('desk.arcade')" :title="t('desk.arcade')" aria-haspopup="dialog" @click="playing=true">
      <span aria-hidden="true">♥</span>
    </button>
    <div class="keys">
      <button type="button" :aria-pressed="!focus" :aria-label="t('desk.clock')" :title="t('desk.clock')" @click="focus=false"></button>
      <button type="button" :aria-pressed="focus" :aria-label="t('desk.focus')" :title="t('desk.focus')" @click="focus=true"></button>
      <button type="button" :aria-label="t('desk.arcade')" :title="t('desk.arcade')" aria-haspopup="dialog" @click="playing=true"></button>
    </div>
    <ArcadeDrawer v-if="playing" :code="code" @close="playing=false" />
  </section>
</template>

<script setup>
import { ref, computed, defineAsyncComponent, onDeactivated } from 'vue'
import { useDeskTime } from '../composables/useDeskTime'
import { useI18n } from 'vue-i18n'
import { useFocusClock } from '../composables/useFocusClock'
import desk from '../assets/focus-desk.webp'

defineProps({ code:Number })
const { t, locale } = useI18n()
const ArcadeDrawer = defineAsyncComponent(() => import('./ArcadeDrawer.vue'))
const { date, clock, uptime } = useDeskTime(locale)
const { time, minutes, seconds, idle, done, running, action, adjust, reset, toggle } = useFocusClock()
const focus = ref(false)
const playing = ref(false)
const digitsText = computed(() => focus.value ? time.value : clock.value)
onDeactivated(() => { playing.value = false })
// Top, upper right, lower right, bottom, lower left, upper left, middle.
const segments = [
  'M3 0H21L18 3H6Z', 'M22 1V16L19 17V4Z', 'M22 35V20L19 19V32Z',
  'M3 36H21L18 33H6Z','M2 35V20L5 19V32Z','M2 1V16L5 17V4Z','M3 18L6 16.5H18L21 18L18 19.5H6Z'
]
const digits = [
  [0,1,2,3,4,5], [1,2], [0,1,3,4,6], [0,1,2,3,6], [1,2,5,6],
  [0,2,3,5,6], [0,2,3,4,5,6], [0,1,2], [0,1,2,3,4,5,6], [0,1,2,3,5,6]
]
</script>

<style scoped>
.focus-desk { container-type:inline-size; position:relative; width:100%; max-width:520px; align-self:center; border-radius:22px; overflow:hidden; background:#061d29; box-shadow:var(--lift) }
img { display:block; width:100%; height:auto }
.display { position:absolute; inset:17% 16% 41% 15.6%; display:flex; flex-direction:column; align-items:center; justify-content:space-evenly; color:#bcffed; background:repeating-linear-gradient(transparent 0 2px,#7bead706 2px 3px); border-radius:10% }
header,.uptime { display:flex; align-items:center; width:59cqw; font-size:clamp(11px,3.55cqw,17px); font-weight:500; line-height:1.2 }
header { justify-content:space-between }
.display .mode { background:#ffda9e17; color:#ffdb9f; border:1px solid #ffdb9f66; border-radius:6px; min-height:clamp(24px,7.6cqw,36px); padding-inline:2cqw; font-weight:600 }
.display .mode:hover { background:#ffda9e; color:#163640 }
.uptime { gap:1.4cqw; color:#b4d8dc; min-height:7cqw; white-space:nowrap }
.uptime i { width:1.7cqw; height:1.7cqw; background:#eab977; border-radius:50% }
.uptime i.ready { background:#70f1b8; box-shadow:0 0 7px #4fffc9 }
.uptime b { margin-left:auto; color:#ffe0a3; font:600 3.7cqw/1 monospace }
.live .clock { width:58cqw }
.clock { width:42cqw; filter:drop-shadow(0 0 5px #60eed453) }
.clock svg { width:100%; display:block; fill:#a9ffea }
.dim { opacity:.075 }
.colon { fill:#ffd191 }
.track { width:41cqw; height:2px; background:#27525b }
.track div { height:100%; background:#ffce86 }
.controls { display:flex; align-items:center; justify-content:center; gap:2cqw }
button { display:grid; place-items:center; cursor:pointer; font:inherit; background:none; color:inherit; border:none; padding:0; touch-action:manipulation }
button:focus-visible { outline:2px solid #fff; outline-offset:1px }
button:disabled { opacity:.45; cursor:default }
.controls button { width:clamp(30px,10cqw,45px); height:clamp(26px,8.6cqw,42px); border-radius:7px; font-size:clamp(18px,6cqw,26px); line-height:1; color:#bcffed; background:#133740; border:1px solid #68c6b366 }
.controls .primary { display:flex; justify-content:center; gap:1.5cqw; color:#0d2e36; background:#ffda9e; width:29cqw; font-size:clamp(12px,3.8cqw,18px); font-weight:700; border-color:#ffe5b9 }
button svg { width:.86em }
.primary svg { fill:currentColor }
.controls button:enabled:hover { filter:brightness(1.16) }
.controls button:active { transform:translateY(1px) }
.cat { position:absolute; inset:67% 75% 10% 1%; border-radius:50% }
.keys { display:flex; position:absolute; inset:60% 37.6% 32.5% 44.7% }
.keys button { flex:1; border-radius:4px }
.keys button:hover,.keys button:focus-visible { background:#fff2a254; outline:1px solid #fff5be }
.cat span { color:#ff917c; font-size:7cqw; position:absolute; right:3%; top:-12%; text-shadow:0 2px 5px #532008; opacity:0 }
.cat:is(:hover,:focus-visible) span { opacity:1 }
@media(prefers-reduced-motion:no-preference) {
  .cat:is(:hover,:focus-visible) span { animation:float-heart 1.5s both }
  @keyframes float-heart { from { transform:scale(.5) } 30% { transform:translateY(-40%) scale(1.2) } to { opacity:0; transform:translateY(-120%) } }
}
</style>
