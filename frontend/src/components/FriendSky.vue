<template>
  <section class="sky" :aria-label="$t('friends.title')">
    <div class="chart">
      <svg class="paths" viewBox="0 0 800 540" preserveAspectRatio="none" aria-hidden="true">
        <ellipse cx="400" cy="270" rx="352" ry="233"/>
        <ellipse v-if="points.length>8" cx="400" cy="270" rx="209" ry="153"/>
        <path v-for="(node,i) in points" :key="node.item.id" :class="{ lit:index===i }"
          :d="'M400 270 Q'+(node.x*.65+150)+' '+(node.y*.5+85)+' '+node.x+' '+node.y"/>
      </svg>
      <div class="system" aria-hidden="true">
        <div class="rings"></div>
        <div class="world"></div>
        <div class="rings near"></div>
      </div>
      <button v-for="(node,i) in points" :key="node.item.id" class="satellite" :aria-label="node.item.name"
        :aria-pressed="index===i" :style="{left:node.x/8+'%',top:node.y/5.4+'%', '--hue':(i*47+162)%360}"
        @click="choose(i)" @focus="index=i" @mouseenter="preview(i)" @mouseleave="stopHover">
        <span class="face">
          <img v-if="node.item.avatar && !missing.has(node.item.avatar)" :src="ossImg(node.item.avatar)" alt="" @error="missing.add(node.item.avatar)">
          <span v-else>{{ node.item.name?.slice(0,1) }}</span>
        </span>
        <span v-if="index===i" class="locator" aria-hidden="true"></span>
      </button>
    </div>
    <nav v-if="pages>1">
      <button :disabled="!page" @click="turn(-1)" :aria-label="$t('photowall.prev')">←</button>
      {{ page+1 }} / {{ pages }}
      <button :disabled="page+1>=pages" @click="turn(1)" :aria-label="$t('photowall.next')">→</button>
    </nav>
  </section>
</template>
<script setup>
import { computed, ref, watch, onBeforeUnmount } from 'vue'
import { ossImg } from '../utils/oss'
const props = defineProps({ items:Array })
const emit = defineEmits(['select'])
const page = ref(0)
const index = ref(0)
let hover
function choose(i) {
  clearTimeout(hover)
  index.value=i
}
// Allow the pointer to cross other orbits on its way to the site link.
function preview(i) {
  clearTimeout(hover)
  hover = setTimeout(() => choose(i),160)
}
function stopHover() { clearTimeout(hover) }
onBeforeUnmount(stopHover)
const missing = ref(new Set())
const pages = computed(() => Math.ceil(props.items.length/13))
const points = computed(() => {
  const size = Math.ceil(props.items.length/pages.value)
  const batch = props.items.slice(page.value*size,(page.value+1)*size)
  const inner = Math.max(0,batch.length-8)
  return batch.map((item,i) => {
    const inside = i<inner
    const angle = (inside ? i/inner+.1875 : (i-inner)/(batch.length-inner)+.5)*Math.PI*2
    return { item, x:400+Math.cos(angle)*(inside?209:352), y:270+Math.sin(angle)*(inside?153:233) }
  })
})
watch(() => points.value[index.value]?.item, item => emit('select',item), { immediate:true })
function turn(delta) { choose(0); page.value+=delta }
</script>
<style scoped>
.sky { width:65%; flex:none; position:relative; align-self:center }
.chart { position:relative; aspect-ratio:800/540; isolation:isolate }
.paths { position:absolute; inset:0; width:100%; height:100%; fill:none; stroke:#8edffd96; stroke-width:1; stroke-dasharray:2 5 }
.paths ellipse { stroke:#89d5f79c; stroke-dasharray:130 6 3 4; filter:drop-shadow(0 0 5px #63d5ff) }
.paths path { stroke:#8ecfea40 }
.paths .lit { stroke:#ffe6a8; stroke-width:2.5; stroke-dasharray:6 3; filter:drop-shadow(0 0 6px #ffbd5f) }
.system { position:absolute; width:23%; aspect-ratio:1; left:50%; top:50%; transform:translate(calc(-50% + var(--dx)),calc(-50% + var(--dy))) rotate(-22deg); transition:transform .55s ease-out; pointer-events:none }
.world,.rings { position:absolute; inset:0; border-radius:50% }
.world { background:radial-gradient(circle at 27% 23%,#fffef39c,transparent 38%,#24173455 59%,#111831ed 76%),linear-gradient(160deg,#ffeabd44,#8b4b6c55),url('../assets/covers/fantasy-3.webp') 75% 55%/auto 130%; box-shadow:inset 3px 4px 6px #fff9d7,inset 10px 8px 24px #ffc48191,0 0 36px #ffcb796b,0 0 95px #87acff77 }
.rings { inset:30% -43%; background:radial-gradient(ellipse closest-side,transparent 62%,#ffdfacb3 63%,transparent 65%,#af864e94 66%,#f5d499db 73%,#fdf1d3 74%,transparent 76%,#f6d797db 78%,#e9bc7ea6 85%,transparent 86% 88%,#ffeac7da 89%,#fff3 91%,transparent 94%,#fbeab1 95%,transparent 97%) }
.near { clip-path:inset(50% 0 0) }
.satellite { position:absolute; transform:translate(-50%,-50%); border-radius:50%; width:clamp(54px,5.45vw,115px); aspect-ratio:1; background:none; border:0; padding:0; color:white; cursor:pointer; perspective:600px }
.face,.locator { position:absolute; inset:0; border-radius:50% }
.face { display:grid; place-items:center; background:radial-gradient(circle at 32% 20%,hsl(var(--hue) 63% 59%),hsl(var(--hue) 60% 19%) 72%); box-shadow:inset 2px 2px 5px #fffb,0 4px 10px #020715b3,0 0 18px hsl(var(--hue) 66% 65% / .46); border:1px solid #c6efffaa; overflow:hidden; font:600 clamp(18px,1.8vw,39px) Georgia,KaiTi,serif; transition:transform .55s }
.face:has(span)::before { content:''; position:absolute; inset:0; background:url('../assets/realm/orbit.webp') 74% 86% / auto 170%; mix-blend-mode:screen; opacity:.37; rotate:-23deg }
.face span { position:relative; text-shadow:0 1px 8px #09142a }
.face img { width:100%; height:100%; object-fit:cover; position:absolute }
.satellite[aria-pressed=true] .face { transform:rotateY(360deg) scale(1.09); border:2px solid #ffdf93; box-shadow:0 0 26px #ffc16f9c }
.locator { inset:-13%; border:2px dashed #ffde9f }
.locator::before { position:absolute; content:''; top:-6px; left:46%; width:9px; height:9px; background:#fff3c4; transform:rotate(45deg) }
nav { display:flex; justify-content:center; align-items:center; gap:20px; margin-top:14px }
nav button { color:#ffda9e; border:1px solid #ffffff4d; border-radius:22px; background:#0f2048; padding:8px 15px }
button:disabled { opacity:.5 }
@media(max-width:950px){ .satellite { width:11% } .chart { aspect-ratio:1.25 } }
@media(max-width:740px){ .sky { width:min(100%,510px) } .chart { aspect-ratio:1.22 } .satellite { width:11.7% } .system { width:21% } }
@media(prefers-reduced-motion:no-preference) {
 .lit { animation:trace .9s linear infinite }
 .locator { animation:scan 24s linear infinite }
 .system { animation:arrive .9s cubic-bezier(.2,.78,.29,1) }
 @keyframes trace { to { stroke-dashoffset:-27 } }
 @keyframes scan { to { transform:rotate(360deg) } }
 @keyframes arrive { from { opacity:.2; scale:.5 } }
}
</style>
