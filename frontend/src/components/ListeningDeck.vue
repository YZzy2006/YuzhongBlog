<template>
  <div class="deck-scene" :class="{ running: playing }" aria-hidden="true" @pointermove="tilt" @pointerleave="reset">
    <div class="deck-plane" ref="plane">
      <div class="sleeve">
        <img :key="art" :src="art" alt="" @error="failed = true">
        <span>Yuzhon</span>
      </div>
      <div class="plinth">
        <div class="rim">
          <div class="wax">
            <div class="label"><img :key="art" :src="art" alt="" @error="failed = true"></div>
          </div>
          <div class="pin"></div>
        </div>
        <div class="lamp"></div>
        <div class="strobe"></div>
        <div class="knob"></div>
        <div class="lever">
          <svg viewBox="0 0 96 202" fill="none">
            <defs><linearGradient id="brass"><stop stop-color="#96572f"/><stop offset=".48" stop-color="#fff6ce"/><stop offset="1" stop-color="#b0774b"/></linearGradient></defs>
            <path d="M68 4V111Q68 119 61 126L22 170" stroke="#291e1b" stroke-width="10"/>
            <path d="M68 4V111Q68 119 61 126L22 170" stroke="url(#brass)" stroke-width="7"/>
            <rect x="57" y="3" width="22" height="22" rx="2" fill="url(#brass)"/>
            <circle cx="68" cy="40" r="22" fill="#25212a" stroke="url(#brass)" stroke-width="5"/>
            <circle cx="68" cy="40" r="12" fill="url(#brass)"/>
            <path d="M63 40H73" stroke="#674b3b" stroke-width="2"/>
            <g transform="rotate(41 23 170)">
              <rect x="14" y="150" width="18" height="36" rx="3" fill="#231e25" stroke="#ce9b68" stroke-width="2"/>
              <path d="M15 156H31M15 162H31M18 181H28" stroke="#c7a681" stroke-width="2"/>
              <path d="M31 157L48 163" stroke="#ffe4bc" stroke-width="3"/>
            </g>
          </svg>
        </div>
      </div>
    </div>
  </div>
</template>
<script setup>
import { ref, computed, watch } from 'vue'
import fallback from '../assets/listening-room.webp'
const props = defineProps({ cover: String, playing: Boolean })
const failed = ref(false)
const plane = ref(null)
const art = computed(() => props.cover && !failed.value ? props.cover : fallback)
watch(() => props.cover, () => { failed.value = false })
const motion = matchMedia('(hover:hover) and (pointer:fine) and (prefers-reduced-motion:no-preference)')
function tilt(e) {
  if (!motion.matches || e.pointerType !== 'mouse') return
  const rect = e.currentTarget.getBoundingClientRect()
  plane.value.style.transform = 'rotateY(' + (e.clientX-rect.left-rect.width/2)/rect.width*12 +
    'deg) rotateX(' + (rect.top+rect.height/2-e.clientY)/rect.height*10 + 'deg)'
}
function reset() { plane.value.style.transform = '' }
</script>
<style scoped>
.deck-scene { width:min(100%,490px); aspect-ratio:1.61; perspective:940px; isolation:isolate; margin:0 auto; pointer-events:auto }
.deck-plane { position:absolute; inset:0; transform-style:preserve-3d; transition:transform .45s cubic-bezier(.2,.65,.25,1); pointer-events:none }
.sleeve { position:absolute; width:49%; left:3%; top:7%; aspect-ratio:1; background:#45384b; border-radius:2%; transform:translateZ(-15px) rotateY(12deg) rotateZ(-10deg);
  box-shadow:-2px 1px #e1c4a1,-5px 3px #5c4541,-10px 25px 32px #030513aa; overflow:hidden }
.sleeve img,.label img { width:100%; height:100%; display:block; object-fit:cover }
.sleeve::after { content:''; position:absolute; inset:0; background:linear-gradient(95deg,#ffffff40,transparent 6%,#0004 7%,transparent 8%),linear-gradient(45deg,#12102060 5%,transparent 50%,#ffffff40); box-shadow:inset 0 1px 2px #fff8 }
.sleeve span { position:absolute; bottom:8%; left:12%; writing-mode:vertical-rl; transform:rotate(180deg); font:italic bold clamp(15px,1.6vw,25px) Georgia,serif; color:ivory; text-shadow:0 1px 10px black }
.plinth { position:absolute; width:71%; right:2%; top:7%; aspect-ratio:1.3; border-radius:6%; transform:rotateX(14deg) rotateZ(6deg) translateZ(18px); transform-style:preserve-3d;
  background:repeating-linear-gradient(2deg,#ffd49508 0 1px,#0b050719 1px 3px,transparent 4px 7px),linear-gradient(140deg,#805444,#3a2322 61%,#724333);
  box-shadow:inset 0 1px 2px #ffdeac, inset 0 -1px #2b1513,0 2px #b4774e,0 6px #4c302b,0 10px #261819,0 28px 35px #020612ad }
.rim { position:absolute; width:71%; top:4%; left:4%; aspect-ratio:1; border-radius:50%; background:conic-gradient(#e9d5c1,#514c51,#fdf1d6,#706367,#e9d5c1); box-shadow:0 2px #392b28,0 6px 8px #170b13,0 0 0 3px #2c1e1a }
.wax { position:absolute; inset:1.6%; border-radius:50%; box-shadow:inset 0 0 0 2px #05060b,inset 0 0 0 3px #ffffff2b;
  background:repeating-radial-gradient(circle,#0404113d 0 1px,#ffffff15 1px 1.8px,transparent 2px 3.5px),
    radial-gradient(circle,transparent 44%,#060710 44.4%,transparent 46% 56%,#030511 57%,transparent 58%),
    conic-gradient(from 32deg,#090813,#252638 8%,#696779 12%,#181828 18%,#04040c 28%,#151522 50%,#4b5064 62%,#161522 68%,#080a14 80%,#090813) }
.label { position:absolute; inset:30%; border-radius:50%; overflow:hidden; box-shadow:0 0 0 4px #090814,0 0 0 5px #544d57 }
.pin,.knob { position:absolute; border-radius:50%; aspect-ratio:1; background:conic-gradient(#85563d,#ffefd7,#b48060,#ffe2a8,#85563d); box-shadow:0 1px 3px #100e13,0 0 0 2px #17131a }
.pin { width:5%; top:47.5%; left:47.5% }
.lever { position:absolute; top:0; right:1%; width:24%; transform-origin:71% 20%; transform:rotate(-24deg) translateZ(9px); filter:drop-shadow(2px 5px 2px #080516a6) }
.lever svg { display:block; width:100% }
.knob { width:9%; right:6%; bottom:8% }
.lamp { width:3%; position:absolute; bottom:12%; right:19%; aspect-ratio:1; border-radius:50%; background:#a95e38; box-shadow:0 0 0 2px #281719 }
.strobe { position:absolute; left:4%; bottom:9%; width:1.3%; height:7%; border-radius:2px; background:#762e1d; box-shadow:0 1px 1px #f9d897 }
.running .strobe { background:#ff9b49; box-shadow:0 0 12px 4px #ff8837a8 }
.rim::after { content:''; position:absolute; inset:.6%; border-radius:50%; background:repeating-conic-gradient(#fff7 0deg .6deg,transparent .6deg 2deg); mask:radial-gradient(closest-side,transparent 97%,black 97%) }
.running .lamp { background:#fff1cb; box-shadow:0 0 12px 4px #ff9936 }
.running .lever { transform:rotate(13deg) translateZ(9px) }
@media(prefers-reduced-motion:no-preference) {
  .lever { transition:transform .82s cubic-bezier(.34,.08,.2,1) }
  .rim::after,.label { animation:revolve 11s linear infinite paused }
  .running .rim::after,.running .label { animation-play-state:running }
  .sleeve img { animation:slideIn .6s ease-out }
  @keyframes revolve { to { transform:rotate(360deg) } }
  @keyframes slideIn { from { opacity:.35; transform:translateX(20%) } }
}
@media(prefers-reduced-motion:reduce){ .deck-plane { transform:none!important } }
</style>
