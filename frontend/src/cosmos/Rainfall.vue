<template>
  <div ref="sky" aria-hidden="true" :class="{ paused }">
    <div v-for="layer in layers" :key="layer.speed" :style="layer.style"></div>
  </div>
</template>
<script setup>
import { computed, onMounted, onBeforeUnmount, ref } from 'vue'
const props=defineProps({ mode:String })
const sky=ref()
const paused=ref(true)
let visible=false, observer
function sync(){ paused.value=!visible || document.hidden }

// Draw two seamless 512px tiles once. Move them by exactly one tile per cycle
// so the compositor can handle rain without repainting the viewport every frame.
const layers=computed(()=>{
  const book=props.mode==='lake'
  return [0,1].map(layer=>{
    const tile=document.createElement('canvas')
    tile.width=tile.height=512
    const c=tile.getContext('2d')
    const slope=book ? 1/16 : 1/4
    if(c) for(let i=0;i<56;i++){
      const x=Math.random()*512,y=Math.random()*512
      const len=4+layer*7+Math.random()*10
      c.strokeStyle='rgba(210,242,255,'+(.09+.11*layer+Math.random()*.14)+')'
      c.beginPath()
      for(const dy of [0,-512]){
        c.moveTo(x,y+dy)
        c.lineTo(x,y+dy+len)
      }
      c.stroke()
    }
    const speed=layer ? '.64s' : '1.14s'
    return {speed,style:{backgroundImage:'url('+tile.toDataURL()+')','--slope':Math.atan(slope)+'rad','--speed':speed}}
  })
})
onMounted(()=>{
  observer=new IntersectionObserver(([entry])=>{visible=entry.isIntersecting;sync()})
  observer.observe(sky.value)
  document.addEventListener('visibilitychange',sync)
})
onBeforeUnmount(()=>{
  observer?.disconnect()
  document.removeEventListener('visibilitychange',sync)
})
</script>
<style scoped>
div { pointer-events:none; position:absolute }
div[aria-hidden] {
  inset:0; width:100%; height:100%; overflow:hidden;
  mask-image:linear-gradient(transparent,#000 18%,#000 80%,transparent)
}
div[aria-hidden] > div { inset:-512px -30vh 0; animation:drizzle var(--speed) linear infinite }
.paused > div { animation-play-state:paused !important }
@keyframes drizzle {
  from { transform:skewX(var(--slope)) translate3d(0,0,0) }
  to { transform:skewX(var(--slope)) translate3d(0,512px,0) }
}
@media(prefers-reduced-motion:reduce){ div[aria-hidden] { display:none } }
</style>
