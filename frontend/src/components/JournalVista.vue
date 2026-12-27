<template>
  <section ref="vista" class="vista" :class="scene" @pointermove="pan" @pointerleave="reset">
    <div class="vista-art" aria-hidden="true">
      <div class="landscape"></div>
      <div class="glaze"></div>
      <div v-if="scene==='study'" class="rain"></div>
      <div v-if="['mail','orbit','film'].includes(scene)" class="lights">
        <i v-for="n in 13" :key="n" :style="{left:n*41.36%100+'%',top:n*n*3.91%97+'%',animationDelay:-n*.69+'s',width:(n%5===0?4:2)+'px'}"></i>
      </div>
    </div>
    <div class="stage">
      <div class="legend">
        <h1 :class="{brush:/[一-龥]/.test(title)}">{{ title }}<i aria-hidden="true">雨</i></h1>
        <slot name="caption" />
      </div>
      <slot/>
    </div>
  </section>
</template>
<script setup>
import { ref, onMounted, onBeforeUnmount } from 'vue'

const vista = ref(null)
const reduceMotion = matchMedia('(prefers-reduced-motion: reduce)')
let visibility
onMounted(() => {
  if (!window.IntersectionObserver) return
  visibility = new IntersectionObserver(([entry]) => {
    entry.target.classList.toggle('offscreen', !entry.isIntersecting)
  })
  visibility.observe(vista.value)
})
onBeforeUnmount(() => visibility?.disconnect())

defineProps({ scene:String, title:String })

// Move scenery independently of links and controls, at most once per paint.
let frame, x, y
onBeforeUnmount(() => cancelAnimationFrame(frame))
function pan(event) {
  if (event.currentTarget.classList.contains('arcade') || event.pointerType !== 'mouse' || reduceMotion.matches) return
  x = event.clientX
  y = event.clientY
  if (frame) return
  const scene = event.currentTarget
  frame = requestAnimationFrame(() => {
    frame = null
    const rect = scene.getBoundingClientRect()
    scene.style.setProperty('--dx', ((x-rect.left)/rect.width-.5)*26+'px')
    scene.style.setProperty('--dy', ((y-rect.top)/rect.height-.5)*16+'px')
  })
}
function reset(event) {
  cancelAnimationFrame(frame)
  frame = null
  event.currentTarget.style.removeProperty('--dx')
  event.currentTarget.style.removeProperty('--dy')
}
</script>
<style scoped>
.vista {
  --gold:#ffda9e; --dx:0px; --dy:0px;
  position:relative; overflow-x:clip; color:#fff7e6; text-align:left;
}
.vista-art,.landscape,.glaze,.lights,.rain { position:absolute; inset:0; pointer-events:none }
/* Only fade the scene, keeping controls and the title crisp. The final
   transparent pixels reveal the actual sky behind the following section. */
.vista-art {
  z-index:-1; bottom:calc(-1 * var(--mist)); overflow:hidden; background:#0a2438;
  mask-image:linear-gradient(#000 calc(100% - 2.2 * var(--mist)),#000d calc(100% - 1.65 * var(--mist)),#0004 var(--edge),transparent);
  --edge:calc(100% - .85 * var(--mist));
}
.vista { --mist:clamp(80px,9vw,165px) }
.vista-art::after {
  content:""; position:absolute; inset:auto -24px -28px; height:calc(2.5 * var(--mist));
  background:var(--art) center 86% / cover; filter:blur(22px); opacity:.6;
  mask-image:linear-gradient(transparent,#000 74%);
}
.landscape { inset:-15px; background:var(--art) var(--focus,center)/cover; transform:translate3d(calc(-1 * var(--dx)),calc(-1 * var(--dy)),0); transition:transform .65s ease-out }
.glaze { background:linear-gradient(90deg,#081729e8 0%,#0a2034ae 27%,#07192b22 63%,transparent),linear-gradient(0deg,#081b33c9,transparent 38%,#07162b26) }
.stage { width:min(86%,1940px); margin:auto; position:relative; padding:110px 0 87px; display:flex; align-items:center; justify-content:space-between; gap:3vw; min-height:clamp(465px,34vw,760px) }
.legend { position:relative; max-width:46%; z-index:2; min-width:0 }
.legend h1 { color:#fff5da; font:italic 500 clamp(56px,6.6vw,142px)/1 Georgia,serif; margin:0; text-shadow:0 4px 22px #07162785 }
.legend h1.brush { font:400 clamp(78px,7.6vw,164px)/1.1 SectionBrush,KaiTi,serif; letter-spacing:.07em }
.legend h1 i { display:inline-block; vertical-align:top; margin:.42em 0 0 .45em; padding:.12em; color:#fff0cc; background:#bb442e; font:normal clamp(16px,1.4vw,30px)/1 SectionBrush,serif; border:1px solid #ffd59d; border-radius:24% 13% 25%; transform:rotate(8deg); text-shadow:none }
.legend :deep(p) { color:#fff1d7; margin:20px 0; font-size:clamp(15px,1.1vw,22px); line-height:1.8; max-width:25em; text-wrap:pretty }
.lights { transform:translate3d(var(--dx),var(--dy),0); transition:transform .38s ease-out }
.offscreen :is(.rain,.lights i) { animation-play-state:paused }
.lights i { border-radius:50%; background:#fff6d7; position:absolute; aspect-ratio:1; box-shadow:0 0 6px 2px #ffba5b96 }
.study { --art:url('../assets/workroom.webp'); --focus:69% 45% }
.study .stage { min-height:clamp(570px,42vw,1020px) }
.study .legend h1.brush { font-size:clamp(84px,8.4vw,175px) }
.study .landscape { transform-origin:72% 48% }
@media(hover:hover) and (prefers-reduced-motion:no-preference) {
  .study:focus-within .landscape { scale:1.045 }
  .study .landscape { transition:transform .6s ease-out,scale .8s cubic-bezier(.25,.8,.25,1) }
}
.study .glaze { background:linear-gradient(90deg,#051428b8,#05162a80 26%,transparent 54%),linear-gradient(0deg,#091434d9,transparent 37%) }
.rain { inset:-280px -16% -10px; transform:skewX(-17deg); opacity:.14; background:linear-gradient(transparent 67%,#adceff88 99%,transparent) 0 0/100% 139px; mask:repeating-linear-gradient(90deg,#000 0 1px,transparent 1px 58px,#000 58px 59px,transparent 59px 149px) }
.orbit { --art:url('../assets/realm/orbit.webp'); --focus:center bottom }
.orbit .stage { min-height:clamp(680px,51vw,1200px); padding-block:100px 75px }
.orbit .legend { width:30% }
.orbit .legend h1.brush { font-size:min(4.92vw,110px); white-space:nowrap }
.orbit .legend h1:not(.brush) { font-size:min(4vw,80px); overflow-wrap:anywhere }
.orbit .legend h1 i { margin-left:.14em }
.orbit .glaze { background:linear-gradient(90deg,#050f21ef,#081f3c88 33%,transparent 73%),linear-gradient(0deg,#040f1dac,transparent 22%) }
.rail { --art:url('../assets/covers/city-1.webp'); --focus:60% 57% }
.rail .stage { min-height:clamp(415px,30vw,800px); align-items:flex-start; padding:clamp(110px,8vw,200px) 0 160px }
.mail { --art:url('../assets/covers/seasons-3.webp'); --focus:center 59% }
.mail .stage { min-height:clamp(510px,37vw,850px) }
.folio { --art:url('../assets/covers/objects-2.webp'); --focus:center 57% }
.film { --art:url('../assets/covers/objects-1.webp'); --focus:center 56% }
.studio { --art:url('../assets/covers/tech-1.webp'); --focus:center 58% }

:is(.folio,.film,.studio,.arcade) .stage { min-height:clamp(420px,34vw,730px); padding-bottom:72px }
:is(.folio,.film,.studio,.arcade) .legend h1.brush { font-size:clamp(64px,6.35vw,142px) }
:is(.folio,.film,.studio,.arcade) .legend h1:not(.brush) { font-size:clamp(44px,5vw,110px); overflow-wrap:anywhere }
@media(prefers-reduced-motion:no-preference) {
  .rain { animation:shower 1.65s linear infinite }
  .lights i { animation:glint 4s infinite alternate ease-in-out }
  .legend { animation:unfold .68s ease-out }
  @keyframes shower { to { transform:skewX(-17deg) translateY(278px) } }
  @keyframes glint { from { opacity:.15; transform:translateY(6px) } to { opacity:.9; transform:translateY(-9px) } }
  @keyframes unfold { from { opacity:0; transform:translateY(12px) } }
}
@media(max-width:900px) {
  .stage { width:90% }
  .legend h1,.legend h1.brush { font-size:clamp(50px,9vw,78px) }
  .legend h1:not(.brush) { font-size:clamp(35px,6vw,58px) }
  .study { --focus:71% 50% }
}
@media(max-width:740px) {
  .stage { flex-direction:column; align-items:stretch; padding:88px 0 52px; gap:12px }
  .legend,.orbit .legend { max-width:none; width:auto }
  .legend :deep(p) { margin:10px 0; font-size:14px }
  .orbit .legend h1.brush,.orbit .legend h1:not(.brush) { font-size:clamp(40px,11.8vw,60px) }
  .orbit .stage { padding:82px 0 36px; min-height:0 }
  .rail .stage { min-height:340px; padding:100px 0 125px }
  .study .stage { padding-top:235px; min-height:570px; justify-content:flex-end }
  .study .glaze { background:linear-gradient(0deg,#09142afc 6%,#12223bbf 39%,transparent 77%) }
  .study { --focus:75% 28% }
  .mail .stage { min-height:0; padding-bottom:62px }
  :is(.folio,.film,.studio,.arcade) .stage { min-height:0; padding-block:85px 53px }
  :is(.folio,.film,.studio,.arcade) .legend h1.brush { font-size:clamp(48px,12vw,72px) }
  :is(.folio,.film,.studio,.arcade) .legend h1:not(.brush) { font-size:clamp(35px,9vw,60px) }
  .vista { --mist:72px }
  .vista-art { background-position:center }
  .glaze { background:linear-gradient(145deg,#07172cdf,transparent 86%),linear-gradient(0deg,#061933aa,transparent 30%) }
}
/* The room and the TV use the same aspect ratio, including when the room is cropped. */
.arcade {
  --art:url('../assets/console-room.webp'); --room-ratio:1962/802; --offset:clamp(50px,calc(96px - 2vw),78px);
  --mist:clamp(45px,5vw,112px); padding-top:var(--offset); overflow-x:clip;
}
.arcade .vista-art { background:#051627; mask-image:linear-gradient(#000 calc(100% - 1.84 * var(--mist)),transparent) }
.arcade .vista-art::after { height:var(--mist); bottom:0; filter:none; background:linear-gradient(transparent,#1a668c5c) }
.arcade .landscape { inset:var(--offset) 0 auto; aspect-ratio:var(--room-ratio); background-size:100% 100%; mask-image:linear-gradient(transparent,#000 5%,#000 91%,transparent) }
.arcade .glaze { background:linear-gradient(90deg,#06172fa6,transparent 34%) }
.arcade .stage { display:block; min-height:0; width:100%; aspect-ratio:var(--room-ratio); padding:0 }
.arcade .legend { position:absolute; top:40%; translate:0 -50%; left:5%; max-width:19% }
.arcade .legend h1.brush { font-size:clamp(52px,6.2vw,148px) }
.arcade .legend h1:not(.brush) { font-size:min(4.8vw,102px) }
.arcade .legend :deep(p) { font-size:clamp(14px,1.1vw,24px); text-shadow:0 2px 4px #040b17 }
@media(min-width:901px) {
  .arcade .legend { top:24%; left:4.8%; max-width:20% }
  .arcade .legend h1.brush { font-size:clamp(46px,4.8vw,122px) }
  .arcade .legend :deep(p) { margin:6px 0; line-height:1.45; font-size:clamp(12px,1.06vw,22px) }
  .arcade .legend :deep(.library-steam-link) { font-size:clamp(13px,1vw,20px) }
  .arcade .legend h1:not(.brush) { font-size:min(4vw,98px) }
}
@media(max-width:900px) {
  .arcade { --offset:0px; padding:0 }
  .arcade .legend { position:relative; top:auto; left:auto; translate:none; width:90%; margin:auto; max-width:none; padding-top:85px }
  .arcade .legend h1:not(.brush) { font-size:44px }
  .arcade .stage { aspect-ratio:auto; padding-bottom:16px }
  .arcade .landscape { display:none }
  .arcade .vista-art { background:radial-gradient(ellipse at 78% 28%,#123362,transparent 59%),#051527 }
  .arcade .glaze { background:linear-gradient(0deg,transparent,#04142555) }
  .arcade .legend :deep(p) { max-width:70% }
  .arcade .legend :deep(.library-steam-link) { position:absolute; right:0; bottom:10px }
}
</style>
