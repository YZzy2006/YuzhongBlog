<template>
  <section class="reel" :aria-label="$t('photowall.title')" @keydown.left.stop.prevent="step(-1)" @keydown.right.stop.prevent="step(1)"
    @touchstart.passive="touch = $event.touches[0].clientX" @touchend.passive="swipe">
    <div class="frames">
      <button v-for="frame in frames" :key="frame.album.id" class="frame" :style="{ '--n':frame.distance, '--depth': Math.abs(frame.distance) }"
        :aria-label="frame.album.name" :aria-current="!frame.distance" :tabindex="frame.distance ? -1 : 0"
        @click="frame.distance ? step(frame.distance) : $emit('open', frame.album)">
        <ArticleCover :custom="frame.album.coverUrl || frame.album.photos?.[0]?.url" :preset="art[frame.album.id % art.length]" />
        <span>{{ frame.album.name }}</span><small>{{ frame.album.createdAt?.slice(0,7) }}</small>
      </button>
    </div>
    <div class="controls">
      <button @click="step(-1)" :aria-label="$t('photowall.prev')">‹</button>
      <div aria-live="polite">
        <button class="open" @click="$emit('open', albums[index])">{{ albums[index]?.name }} ↗</button>
        <small>{{ index+1 }} / {{ albums.length }}　{{ albums[index]?.photoCount || 0 }} {{ $t('photowall.photos') }}</small>
      </div>
      <button @click="step(1)" :aria-label="$t('photowall.next')">›</button>
    </div>
  </section>
</template>
<script setup>
import { computed, ref, watch, nextTick } from 'vue'
import ArticleCover from './ArticleCover.vue'
const props = defineProps({ albums:Array, art:Array })
defineEmits(['open'])
const index = ref(0)
let touch = 0
watch(() => props.albums, () => { index.value = 0 })
const frames = computed(() => {
  const n = props.albums.length
  const offsets = Array.from({length:Math.min(n,5)}, (_,i) => i - Math.floor(Math.min(n,5)/2))
  return offsets.map(distance => ({ distance, album:props.albums[(index.value + distance + n)%n] }))
})
async function step(delta) {
  const reel = document.activeElement?.closest('.frames')
  index.value = (index.value + delta + props.albums.length) % props.albums.length
  await nextTick()
  reel?.querySelector('[aria-current=true]')?.focus({ preventScroll:true })
}
function swipe(e) {
  const delta = touch - e.changedTouches[0].clientX
  if (Math.abs(delta)>40) step(Math.sign(delta))
}
</script>
<style scoped>
.reel { background:radial-gradient(ellipse at 50% 12%,#514840,#26252a 67%,#131d27); overflow:hidden; padding:26px 0 19px; border-radius:22px; color:#fff8ed; touch-action:pan-y pinch-zoom }
.frames { height:clamp(154px,22vw,288px); display:grid; place-items:center; position:relative; perspective:1100px }
.frames::before,.frames::after { content:''; position:absolute; height:9px; top:5%; width:100%; background:repeating-linear-gradient(90deg,#d6bb9e44 0 11px,transparent 11px 20px) }
.frames::after { top:91% }
button { color:inherit; font:inherit; padding:0; border:0; cursor:pointer; background:none }
.frame { position:absolute; width:clamp(195px,34%,438px); aspect-ratio:1.6; display:grid; grid-template-columns:minmax(0,1fr) auto; align-items:center; gap:6px; padding:8px 8px 6px; background:#faf3e4; border-radius:5px; box-shadow:0 14px 26px #04040880; color:#382f2b; z-index:calc(5 - var(--depth)); transform:translateX(calc(var(--n) * 67%)) translateZ(calc(var(--depth) * -120px)) rotateY(calc(var(--n) * -25deg)); filter:brightness(calc(1 - var(--depth) * .24)) }
.frame .article-cover { grid-column:1/-1; width:100%; aspect-ratio:1.88 }
.frame span { text-align:left; padding-left:6px; font:italic 600 clamp(13px,1vw,16px) Georgia,serif; overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
.frame small { font:12px Georgia,serif }
.controls { margin:16px auto 0; display:flex; justify-content:center; gap:22px; align-items:center; text-align:center }
.controls>button { font:30px/1 Georgia; width:42px; height:42px; background:#ffffff12; border-radius:50%; border:1px solid #fff3 }
.controls>button:hover { background:#ffffff30 }
.controls>div { width:42%; max-width:275px }
.open { max-width:100%; text-overflow:ellipsis; overflow:hidden; white-space:nowrap; font-weight:600 }
.controls small { display:block; color:#f6ce9e; font-size:12px; margin-top:2px }
@media(max-width:640px) { .frame { width:60%; padding:5px } .frames { height:40vw } .controls { gap:8px } }
@media(prefers-reduced-motion:no-preference){ .frame { transition:transform .56s cubic-bezier(.2,.85,.22,1),filter .45s } .frame:hover { translate:0 -5px } }
</style>
