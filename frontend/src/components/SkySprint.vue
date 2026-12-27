<template>
  <section class="sprint">
    <div class="world">
      <canvas ref="canvas" :aria-label="t('desk.dash')" @pointerdown.prevent="jump"></canvas>
      <div class="hud" v-if="mode!=='error'">
        <b>{{ displayTime }} s</b>
        <div class="distance"><i :style="{width:progress+'%'}"></i></div>
        <span>{{ rank }}/5</span>
        <button v-if="mode==='race'" :aria-label="t('desk.pause')" @click="pause">Ⅱ</button>
      </div>
      <div v-if="mode==='error'" class="message">{{ t('desk.fail') }}</div>
      <div v-else-if="mode!=='race'" class="menu">
        <strong v-if="mode==='finished'">{{ t('desk.finish') }} · {{ t('desk.position') }} {{ rank }}/5</strong>
        <span v-if="mode==='ready'">{{ t('desk.goal') }}</span>
        <span v-if="best">{{ t('desk.record') }} {{ best }} s</span>
        <button class="gold" @click="start">{{ t('desk.'+({ready:'go',paused:'resumeGame',finished:'retry'}[mode])) }}</button>
      </div>
      <div v-else-if="fault" class="message">{{ t('desk.respawn') }}</div>
    </div>
    <footer>
      <button :aria-label="t('desk.left')" @pointerdown="steer($event,-1)" @lostpointercapture="release" @contextmenu.prevent>◀</button>
      <button class="gold" @pointerdown.prevent="jump" @click="keyboardJump">{{ t('desk.jump') }}</button>
      <button :aria-label="t('desk.right')" @pointerdown="steer($event,1)" @lostpointercapture="release" @contextmenu.prevent>▶</button>
      <span>{{ t('desk.help') }}</span>
    </footer>
  </section>
</template>
<script setup>
import { onBeforeUnmount,onMounted,ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { newRace, stepRace, finish } from '../utils/skyRace'
import { skyTrack } from '../utils/skyTrack'

const { t }=useI18n()
const canvas=ref(null), mode=ref('ready'), rank=ref(5), displayTime=ref('0.00'), progress=ref(0)
const fault=ref(false), best=ref('')
let race=newRace(), view, observer, frame, previous, pointer
const keys=new Set()
const bestKey='journal.sprint.best'
function update() {
  const player=race.runners[0]
  rank.value=player.rank || 1+race.runners.filter(r=>r.s>player.s).length
  displayTime.value=race.time.toFixed(2)
  progress.value=Math.min(100,player.s/finish*100)
  fault.value=player.wait>0
  if (race.done) {
    mode.value='finished'
    if (!best.value || Number(best.value)>race.time) {
      best.value=displayTime.value
      try { localStorage.setItem(bestKey,best.value) } catch {}
    }
  }
  view.draw(race,mode.value)
}
function loop(now) {
  if (mode.value!=='race') return
  const dir=pointer?.dir ?? (Number(keys.has('ArrowRight')||keys.has('KeyD'))-Number(keys.has('ArrowLeft')||keys.has('KeyA')))
  let dt=Math.min(.1,(now-previous)/1000)
  previous=now
  while(dt>0) {
    const step=Math.min(1/100,dt)
    stepRace(race,step,dir)
    dt-=step
  }
  update()
  if (!race.done) frame=requestAnimationFrame(loop)
}
function start() {
  if (!view || mode.value==='race') return
  if (race.done) race=newRace()
  previous=performance.now()
  mode.value='race'
  frame=requestAnimationFrame(loop)
}
function pause() {
  keys.clear()
  pointer=null
  if(mode.value!=='race') return
  cancelAnimationFrame(frame)
  mode.value='paused'
}
function jump() {
  if(mode.value==='race') race.runners[0].jumpBuffer=.13
}
function keyboardJump(e) { if(!e.detail) jump() }
function steer(e,dir) {
  e.currentTarget.setPointerCapture(e.pointerId)
  pointer={ id:e.pointerId,dir }
}
function release(e) { if(pointer?.id===e.pointerId) pointer=null }
function key(e) {
  if (!['ArrowLeft','ArrowRight','KeyA','KeyD','KeyW','ArrowUp','KeyP','Space'].includes(e.code)) return
  if (e.altKey || e.metaKey || e.ctrlKey) return
  if (mode.value!=='race' && e.code==='Space' && e.target.closest?.('button:focus-visible')) return
  e.preventDefault()
  e.stopPropagation()
  if(e.type==='keyup') { keys.delete(e.code); return }
  if(e.repeat) return
  keys.add(e.code)
  if(e.code==='KeyP') mode.value==='race' ? pause() : start()
  if(['Space','ArrowUp','KeyW'].includes(e.code)) mode.value==='race' ? jump() : start()
}
function visibility() { if(document.hidden) pause() }
onMounted(()=>{
  try { best.value=localStorage.getItem(bestKey) || '' } catch {}
  try {
    view=skyTrack(canvas.value)
    update()
  } catch(error) {
    mode.value='error'
    console.error(error)
    return
  }
  observer=new ResizeObserver(()=>{view.resize();view.draw(race,mode.value)})
  observer.observe(canvas.value)
  window.addEventListener('keydown',key,true)
  window.addEventListener('keyup',key,true)
  window.addEventListener('blur',pause)
  document.addEventListener('visibilitychange',visibility)
})
onBeforeUnmount(()=>{
  cancelAnimationFrame(frame)
  observer?.disconnect()
  window.removeEventListener('keydown',key,true)
  window.removeEventListener('keyup',key,true)
  window.removeEventListener('blur',pause)
  document.removeEventListener('visibilitychange',visibility)
  view?.dispose()
})
</script>
<style scoped>
.world { position:relative; isolation:isolate; overflow:hidden; height:clamp(200px,61dvh,490px); border-radius:14px; background:linear-gradient(#54bdf8,#c6f3ff 57%,#fff5d1) }
canvas { display:block; width:100%; height:100%; touch-action:none }
.hud,footer,.menu { display:flex; align-items:center; gap:10px }
.hud { position:absolute; inset:12px 12px auto; color:white; font:700 14px monospace; pointer-events:none }
.hud b,.hud span,.hud button,.message { padding:8px 11px; color:#fff; background:#192653d9; border-radius:12px }
.distance { flex:1; height:10px; background:#19265388; border-radius:20px; overflow:hidden }
.distance i { display:block; height:100%; background:#ffce55; border-radius:inherit }
button { cursor:pointer; pointer-events:auto; touch-action:none; user-select:none; color:#dffaff; border:0; background:#265078; min-height:40px; min-width:42px; font:700 16px/1 system-ui; border-radius:12px; box-shadow:inset 0 -4px #00133340 }
button:active { transform:translateY(2px) }
.gold { color:#482625; background:linear-gradient(#ffed86,#ffac43); padding:0 24px }
.menu,.message { position:absolute; left:50%; top:29%; transform:translate(-50%,-50%); text-align:center; color:white; font-size:14px }
.menu { flex-direction:column; gap:6px; width:max-content; max-width:92%; background:#14274be3; padding:12px 22px; border:1px solid #fff5; border-radius:18px }
.menu strong { color:#ffe49d; font-size:20px }
footer { margin-top:12px; justify-content:center; user-select:none }
footer span { font-size:13px; color:#d3e7ed; margin-left:10px }
footer button { flex:1; max-width:90px; min-height:46px; padding:0 }
@media(max-width:670px){footer span{display:none} footer button {max-width:none} .menu{top:31%;font-size:13px} .world{height:min(58dvh,114vw)} }
@media(max-height:500px){.world{height:54dvh}.menu{top:58%;padding:8px 14px}.menu span{display:none}}
</style>
