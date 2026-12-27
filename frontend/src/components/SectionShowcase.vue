<template>
  <JournalVista class="showcase" :scene="scene" :title="title">
    <template #caption><slot /></template>
    <div v-if="active || scene==='arcade'" class="exhibit" @keydown.left.prevent="step(-1)" @keydown.right.prevent="step(1)">
      <div v-if="active" class="objects" :key="scene==='arcade' ? scene : active.id" :class="{ racing:active.race }">
        <button v-if="scene==='arcade'" class="mainprint television" type="button" :aria-label="active.label" @click="open">
          <template v-if="!active.race">
            <ArticleCover class="ambient" :custom="active.src" :preset="active.art"/>
            <ArticleCover class="poster" :custom="active.src" :preset="active.art"/>
            <span class="game-name">{{ active.label }}</span>
          </template>
        </button>
        <template v-else-if="scene==='film'">
          <button v-for="item in neighbours" :key="item.data.id" type="button" class="print"
            :class="{ mainprint: !item.offset }" :style="{ '--slot':item.offset }"
            :aria-label="item.data.label" @click="item.offset ? step(item.offset) : open()">
            <ArticleCover :custom="item.data.src" :preset="item.data.art" />
          </button>
        </template>
        <button v-else-if="scene==='folio'" type="button" class="book" @click="open">
          <ArticleCover :custom="active.src" :preset="active.art"/>
          <span class="leaf">
            <small>{{ active.date }}</small><b>{{ active.label }}</b>
            <span class="excerpt">{{ active.detail }}</span><i>↗</i>
          </span>
        </button>
        <button v-else type="button" class="window" @click="open">
          <span class="chrome"><i></i>{{ active.label }}</span>
          <ArticleCover :custom="active.src" :preset="active.art"/>
          <span v-if="active.detail" class="stack">{{ active.detail }}</span>
        </button>
      </div>
      <div v-if="active && scene==='arcade'" class="game-fan" @touchstart.passive="touchStart"
        @touchend="touchEnd" @touchcancel="origin=null">
        <button v-for="item in neighbours" :key="item.data.id" type="button"
          :class="['sleeve', { current:!item.offset }]" :style="{ '--slot':item.offset }"
          :aria-label="item.data.label" :title="item.data.label" :aria-current="item.offset ? undefined : 'true'"
          @click="item.offset ? step(item.offset) : open()">
          <ArticleCover :custom="item.data.src" :preset="item.data.art" />
        </button>
      </div>
      <div v-if="active" class="select">
        <button v-if="items.length>1" type="button" :aria-label="$t('photowall.prev')" @click="step(-1)">‹</button>
        <button type="button" class="choice" :title="active.label" :aria-label="active.label" @click="open">
          <small>{{ String(index+1).padStart(2,'0') }} / {{ String(items.length).padStart(2,'0') }}</small>
          <span aria-live="polite">{{ scene==='folio'||scene==='studio' ? $t('about.viewProfile') : active.label }}</span>
          <span aria-hidden="true">{{ active.external ? '↗' : '→' }}</span>
        </button>
        <button v-if="items.length>1" type="button" :aria-label="$t('photowall.next')" @click="step(1)">›</button>
      </div>
    </div>
  </JournalVista>
</template>
<script setup>
import { computed,ref,watch } from 'vue'
import ArticleCover from './ArticleCover.vue'
import JournalVista from './JournalVista.vue'
const props = defineProps({ scene:String, title:String, items:{type:Array,required:true} })
const emit = defineEmits(['open'])
const index = ref(0)
const active = computed(() => props.items[index.value])
watch(() => props.items, (items,old) => {
  if (props.scene!=='arcade') { index.value=0; return }
  const previous = old?.[index.value]?.id
  const keep = items.findIndex(item => item.id===previous)
  index.value = keep>=0 ? keep : Math.max(0,items.findIndex(item => item.race))
}, { flush:'sync', immediate:true })
let origin
function touchStart(e) { origin=e.touches.length===1 ? e.touches[0] : null }
function touchEnd(e) {
  if (!origin) return
  const dx=e.changedTouches[0].clientX-origin.clientX
  const dy=e.changedTouches[0].clientY-origin.clientY
  origin=null
  if (Math.abs(dx)>32 && Math.abs(dx)>Math.abs(dy)*1.3) {
    if (e.cancelable) e.preventDefault()
    step(dx<0?1:-1)
  }
}
function wrapped(delta) { return (index.value + delta + props.items.length) % props.items.length }
function step(delta) { index.value = wrapped(delta) }
function open() { emit('open', active.value) }
const neighbours = computed(() => [0,1,-1].slice(0,props.items.length).map(offset => ({
  offset, data:props.items[wrapped(offset)]
})))
</script>
<style scoped>
.exhibit { position:relative; width:min(48%,780px); display:grid; grid-template-columns:minmax(0,1fr); justify-items:center; gap:24px; perspective:1200px; min-width:0 }
.objects { position:relative; width:100%; grid-template-columns:minmax(0,1fr); grid-template-rows:minmax(0,1fr); aspect-ratio:2.32; perspective:1200px; display:grid; place-items:center; transform:translate3d(var(--dx),var(--dy),0); transition:transform .6s ease-out }
button { appearance:none; padding:0; cursor:pointer; border:0; color:inherit; background:none; font:inherit }
.book,.window,.print { transition:transform .5s cubic-bezier(.2,.7,.22,1); box-shadow:0 14px 28px #071a3080 }
.book { width:83%; min-height:0; height:100%; display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); grid-template-rows:minmax(0,1fr); transform:rotateY(-12deg) rotateX(14deg) rotateZ(4deg); background:#fff5de; border:5px solid #81452a; border-radius:9px 16px 16px 9px; box-shadow:0 3px #e7cc9f,0 6px #b79970,0 9px #703319,0 24px 28px #130c1880 }
.book .article-cover,.window .article-cover,.print .article-cover { width:100%; height:100%; min-height:0; aspect-ratio:auto; border-radius:inherit }
.book .article-cover { border:8px solid #ffefd2; border-radius:4px 12% 2% 3% }
.leaf { display:flex; flex-direction:column; align-items:flex-start; justify-content:center; position:relative; gap:8%; padding:10% 11%; color:#382d23; font:600 clamp(15px,1.52vw,30px)/1.42 Georgia,STSong,SimSun,serif; text-align:left; overflow:hidden; background:linear-gradient(90deg,#90623a52,transparent 12%); overflow-wrap:anywhere }
.leaf b,.excerpt { display:-webkit-box; -webkit-box-orient:vertical; -webkit-line-clamp:2; overflow:hidden }
.leaf small,.leaf i { color:#97452b; font:italic .64em Georgia,serif }
.excerpt { font-weight:400; font-size:.63em; line-height:1.65; color:#735d47 }
.leaf i { position:absolute; right:9%; bottom:6%; font-size:1em }
.window { display:grid; position:relative; grid-template-columns:minmax(0,1fr); min-width:0; min-height:0; grid-template-rows:34px minmax(0,1fr); width:80%; height:100%; border:1px solid #ffe4b9a6; border-radius:15px; background:#142c3b; transform:rotateY(-12deg) rotateZ(3deg); box-shadow:10px -10px #80c8cc75,20px -20px #b0f2ff24,0 20px 45px #001023a6 }
.window .article-cover { border-radius:0 0 14px 14px }
.chrome { padding:0 16px 0 66px; text-align:left; align-self:center; font-size:13px; white-space:nowrap; text-overflow:ellipsis; overflow:hidden; position:relative }
.chrome i { position:absolute; left:14px; top:calc(50% - 4px); width:8px; height:8px; background:#ff9685; border-radius:100%; box-shadow:14px 0 #ffcd77,28px 0 #83dbc4 }
.stack { position:absolute; bottom:8%; right:-5%; background:#081c31ed; border:1px solid #9cdbd888; border-radius:8px; padding:8px 14px; color:#b2fcec; font:13px monospace; max-width:90%; overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
.print { position:absolute; width:44%; height:83%; transform:translateX(calc(var(--slot)*65%)) rotateZ(calc(-6deg + var(--slot)*5deg)) rotateY(calc(var(--slot)*-24deg)) scale(.79); background:#202126; padding:18px 6px }
.film .print::after { content:''; position:absolute; inset:5px 6%; background:repeating-linear-gradient(90deg,#ffdfae 0 7px,transparent 7px 15px) top / 100% 7px repeat-x,repeating-linear-gradient(90deg,#ffdfae 0 7px,transparent 7px 15px) bottom / 100% 7px repeat-x }
.print.mainprint { z-index:1; width:53%; height:94%; transform:rotateZ(-4deg) }
.select,.choice { display:flex; align-items:center; justify-content:center; min-width:0 }
.select { padding:0 4px; max-width:95%; border-radius:32px; border:1px solid #ffe6b287; background:#081e31e8; color:#fff2d4; box-shadow:0 7px 19px #09182a33 }
.select button { height:42px; padding-inline:14px; font-size:25px; border-radius:24px }
.select .choice { gap:12px; font-size:14px; font-weight:600 }
.choice small { font:italic 14px Georgia,serif; white-space:nowrap; color:#ffd390 }
.choice span { text-overflow:ellipsis; white-space:nowrap; overflow:hidden }
.select button:hover { background:#ffffff20 }
@media (hover:hover) and (prefers-reduced-motion:no-preference) {
  .book:hover,.window:hover,.print.mainprint:hover { transform:rotateY(0) scale(1.035) }
  .print:not(.mainprint):hover { translate:0 -8px }
}
@media(prefers-reduced-motion:no-preference) {
  .objects { animation:lift .45s ease-out }
  @keyframes lift { from { opacity:.4; translate:0 8px } }
}
@media(max-width:980px) {
  .exhibit { width:52% }
  .book { width:94% }
  .leaf { font-size:15px; padding:8% }
  .leaf .excerpt { display:none }
}
@media(max-width:740px) {
  .exhibit { width:min(100%,475px); margin:8px auto 0; gap:16px }
  .objects { aspect-ratio:2.1 }
  .window { width:88%; grid-template-rows:27px minmax(0,1fr) }
  .stack { padding:5px 8px; font-size:11px }
  .select button { padding-inline:11px }
  .film .print { padding-block:13px }
  .film .print::after { background-size:100% 4px }
}
.arcade .exhibit { position:absolute; width:100%; inset:0; display:block; margin:0; pointer-events:none }
/* Inner bezel corners on the 1962 × 802 photo: (1039,80), (1916,54), (1916,486), (1037,477). */
.arcade .objects {
  position:absolute; aspect-ratio:auto; inset:6.7% 2.3% 39.35% 52.82%; width:auto; transform:none; animation:none;
  clip-path:polygon(.23% 6%,100% 0,100% 100%,0 98%); background:#0a182c;
}
.television { position:absolute; inset:0; width:100%; height:100%; pointer-events:auto; text-align:left; overflow:hidden }
.television .article-cover { position:absolute; inset:0; width:100%; height:100%; border-radius:0; max-height:none }
.television .ambient { opacity:.62 }
.television .ambient::after { content:''; position:absolute; inset:0; background:linear-gradient(110deg,#001e34ec 5%,#02152dad 40%,transparent 74%) }
.television .poster { inset:12% 13% auto auto; width:auto; height:80%; aspect-ratio:2/3; border:1px solid #fffc; border-radius:5%; box-shadow:0 8px 22px #000b; transform:perspective(800px) rotateY(-10deg); transition:transform .36s ease-out }
.television .poster :deep(img) { object-fit:contain }
.television:hover .poster { transform:scale(1.06) }
.television:focus-visible .poster { outline:4px solid #fff }
.game-name { display:-webkit-box; -webkit-box-orient:vertical; -webkit-line-clamp:3; position:absolute; top:55%; left:7%; width:46%; transform:translateY(-50%); font:bold clamp(16px,2.14vw,48px)/1.2 system-ui; color:white; text-shadow:0 2px 12px #000; overflow:hidden; overflow-wrap:anywhere; text-wrap:balance }
.game-fan {
  position:absolute; top:42%; left:3.6%; width:22%; aspect-ratio:1.62; pointer-events:auto;
  perspective:46vw; touch-action:pan-y pinch-zoom; isolation:isolate;
}
.game-fan::before {
  content:''; position:absolute; inset:-20% -14%;
  background:radial-gradient(ellipse,#7fa1ea6e,transparent 70%); pointer-events:none
}
.sleeve {
  position:absolute; inset:0 auto 0 29.5%; width:41%; height:100%; border-radius:6%;
  border:clamp(1px,.13vw,3px) solid #f5cf91; overflow:hidden; background:#17324b;
  box-shadow:0 .65vw 1.6vw #02081ebd,0 0 .75vw #ffd0844d;
  transform:translateX(calc(var(--slot)*87%)) rotateY(calc(var(--slot)*-28deg)) scale(.84);
  transform-origin:center; -webkit-tap-highlight-color:transparent;
}
.sleeve.current { z-index:2; transform:translateZ(1vw); border-color:#ffe0a6 }
.sleeve .article-cover { width:100%; height:100%; aspect-ratio:auto }
.sleeve :deep(img) { -webkit-user-drag:none }
.sleeve:focus-visible { outline:3px solid #fff; outline-offset:3px }
@media(prefers-reduced-motion:no-preference) {
  .sleeve { transition:transform .42s cubic-bezier(.2,.75,.22,1),filter .25s,box-shadow .3s }
  .sleeve.current { animation:float-sleeve 4.4s ease-in-out infinite }
  .offscreen .sleeve.current { animation-play-state:paused }
  @keyframes float-sleeve { 50% { translate:0 -3% } }
}
@media(hover:hover) {
  .sleeve:hover { filter:brightness(1.12); box-shadow:0 .7vw 1.6vw #02081ecc,0 0 1.2vw #ffcb80b3 }
  .sleeve:not(.current):hover { transform:translateX(calc(var(--slot)*94%)) rotateY(calc(var(--slot)*-16deg)) scale(.91) }
  .sleeve.current:hover { transform:translateZ(2vw) scale(1.045) }
}
.arcade .select {
  position:absolute; pointer-events:auto; top:80%; left:14.6%; transform:translateX(-50%); width:min(26%,365px);
  border-color:#95c8ff80; color:white; background:linear-gradient(110deg,#0c2135f7,#071525ec);
  box-shadow:0 8px 24px #020e22ad,inset 0 1px #fff2;
}
.arcade .choice { flex:1; gap:clamp(6px,.8vw,12px) }
.arcade .choice span:last-child { flex-shrink:0 }
.arcade .select button { height:50px; padding-inline:clamp(9px,1vw,16px) }
.arcade .select button:focus-visible { outline:2px solid #ffcf8c; outline-offset:-3px }
.arcade .racing { background:transparent }
.arcade .racing .television:focus-visible { box-shadow:inset 0 0 0 6px #fff }
.arcade small { color:#ffcf8c }
@media(prefers-reduced-motion:no-preference) {
  .arcade .television::after { content:''; position:absolute; inset:0; background:linear-gradient(115deg,transparent 32%,#fef5d92e,transparent 65%); transform:translateX(-100%) }
  .arcade .television:hover::after { transform:translateX(100%); transition:transform .74s }
}
@media(min-width:901px) and (max-width:1170px), (max-width:375px) {
  .arcade .choice small { display:none }
}
@media(max-width:900px) {
  /* Crop just the window, keeping the entire pegboard and the screen together. */
  .arcade .exhibit { --fan:min(66vw,330px); position:relative; width:131%; margin:0 0 54px -31%; aspect-ratio:var(--room-ratio) }
  .arcade .exhibit:has(.game-fan) { margin-bottom:calc(var(--fan) / 1.62 + 70px) }
  .game-fan { top:97%; left:61.83%; transform:translateX(-50%); width:var(--fan); perspective:calc(var(--fan)*2.1) }
  .arcade .exhibit::before { content:''; position:absolute; inset:0; background:var(--art) center/100% 100%; mask-image:linear-gradient(transparent,#000 6%,#000 90%,transparent) }
  .arcade .select { top:calc(97% + var(--fan) / 1.62 + 16px); left:61.83%; width:min(69%,394px) }
  .arcade .game-name { font-size:clamp(12px,3.24vw,24px) }
  .arcade .select button { height:44px; padding-inline:12px }
}
@media(prefers-reduced-motion:reduce){ .television .poster { transition:none; transform:none } }
</style>
