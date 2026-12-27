<template>
  <section class="showcase" @keydown.space.stop @keydown.left.prevent.stop="step(-1)" @keydown.right.prevent.stop="step(1)">
    <header>
      <router-link :to="'/'+current.kind">
        <svg viewBox="0 0 24 24"><path d="m3 7 9-5 9 5-9 5zM3 12l9 5 9-5M3 17l9 5 9-5"/></svg>
        {{ $t('nav.'+current.kind) }}
      </router-link>
      <div class="switch">
        <button @click="step(-1)" :aria-label="$t('home.prevSlide')"><svg viewBox="0 0 24 24"><path d="m15 5-7 7 7 7"/></svg></button>
        <button @click="step(1)" :aria-label="$t('home.nextSlide')"><svg viewBox="0 0 24 24"><path d="m9 5 7 7-7 7"/></svg></button>
      </div>
    </header>
    <div class="stack" @touchstart.passive="start = $event.touches[0]" @touchend.passive="swipe">
      <Transition :name="direction>0?'forward':'back'">
        <router-link class="print" :key="current.to" :to="current.to">
          <img v-if="ready" :src="cover" alt="" :data-original="current.image" @error="onError" />
          <div aria-live="polite">
            <strong>{{ current.name || $t('nav.'+current.kind) }}</strong>
            <svg viewBox="0 0 24 24"><path d="M5 19 19 5M6 5h13v13"/></svg>
          </div>
        </router-link>
      </Transition>
    </div>
    <div class="marks" aria-hidden="true"><i v-for="(_,i) in items" :key="i" :class="{ here:i===index }"></i></div>
  </section>
</template>
<script setup>
import { computed, ref, onMounted } from 'vue'
import { useI18n } from 'vue-i18n'
import request from '../utils/request'
import { ossImg } from '../utils/oss'
import { cachedFetch } from '../utils/cache'
import study from '../assets/home/11-study.webp'
import lake from '../assets/home/07-lake.webp'
const { locale } = useI18n()
const projects = ref([])
const ready = ref(false)
const albums = ref([])
const index = ref(0)
const direction = ref(1)
const broken = ref(new Set())
const items = computed(() => {
  const slides = []
  for (let i=0; i<4; i++) {
    const project = projects.value[i]
    const album = albums.value[i]
    if (project || !i) slides.push({
      kind:'projects', name:locale.value==='en-US' && project?.nameEn || project?.name,
      image:project?.coverImage, to:project ? '/projects/'+project.id : '/projects'
    })
    if (album || !i) slides.push({
      kind:'photowall', name:album?.name, image:album?.coverUrl || album?.photos?.[0]?.url,
      to:album ? '/photowall?album='+album.id : '/photowall'
    })
  }
  return slides
})
const current = computed(() => items.value[index.value])
const cover = computed(() => current.value.image && !broken.value.has(current.value.image)
  ? ossImg(current.value.image) : current.value.kind==='projects' ? study : lake)
function onError(e) {
  const src = e.target.dataset.original
  if (src) broken.value.add(src)
}
function step(delta) {
  direction.value = delta
  index.value = (index.value + items.value.length + delta) % items.value.length
}
let start
function swipe(e) {
  if (!start) return
  const dx = e.changedTouches[0].clientX - start.clientX
  const dy = e.changedTouches[0].clientY - start.clientY
  if (Math.abs(dx) > Math.max(40, Math.abs(dy)*2)) step(dx > 0 ? -1 : 1)
  start = null
}
onMounted(() => {
  cachedFetch('home:projects', () => request.get('/api/projects'), 300000)
    .then(data => { projects.value = data || [] }).catch(() => {}).finally(() => { ready.value = true })
  cachedFetch('home:albums', () => request.get('/api/photowall/albums?page=0&size=4'), 300000)
    .then(data => { albums.value = data?.content || [] }).catch(() => {})
})
</script>
<style scoped>
.showcase { padding:14px 6% 15px; background:linear-gradient(130deg,#234e58ba,#103246a6); color:white; overflow:hidden; border-radius:22px; border:1px solid #ffffff47; box-shadow:var(--lift); backdrop-filter:blur(18px) }
header,header a,.switch,.print div,.marks { display:flex; align-items:center; gap:8px }
header { justify-content:space-between; margin-bottom:21px }
a { color:inherit!important; text-decoration:none }
header a { font-size:17px; font-weight:600 }
svg { width:18px; stroke:currentColor; stroke-width:1.8; stroke-linecap:round; stroke-linejoin:round; fill:none; flex:none }
header a svg { width:22px; color:#ffe0ab }
button { display:grid; place-items:center; background:#ffffff1c; color:white; width:34px; height:34px; border:0; border-radius:50%; cursor:pointer }
button:hover { background:#ffffff38 }
.stack { position:relative; aspect-ratio:1.78; max-height:275px; margin:0 3%; perspective:760px; touch-action:pan-y pinch-zoom }
.stack::before,.stack::after,.print { position:absolute; inset:0; border-radius:13px; background:#c4e4de; box-shadow:0 6px 15px #051c2f47; transform-origin:50% 90% }
.stack::before,.stack::after { content:''; transform:rotate(-5deg) translateY(-2px); opacity:.72 }
.stack::after { transform:rotate(5deg) translateY(-2px); background:#ffe2b5 }
.print { z-index:1; display:flex; flex-direction:column; padding:5px; background:#fffaf0; overflow:hidden }
.print img { width:100%; flex:1; min-height:0; object-fit:cover; border-radius:9px }
.print div { margin-top:auto; justify-content:space-between; padding:7px 6px 3px; font-size:14px; color:#203342 }
.print strong { overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
.marks { justify-content:center; margin-top:18px; gap:5px }
.marks i { background:#ffffff57; width:5px; height:5px; border-radius:6px }
.marks .here { width:20px; background:#ffe0af }
@media (prefers-reduced-motion:no-preference) {
  .forward-enter-active,.back-enter-active,.forward-leave-active,.back-leave-active,.print,.marks i { transition:transform .5s cubic-bezier(.2,.8,.18,1),opacity .36s,width .36s }
  .print:hover { transform:translateY(-4px) rotateX(6deg) }
  .forward-enter-from,.back-leave-to { opacity:0; transform:translateX(70%) rotate(18deg) rotateY(-30deg) }
  .back-enter-from,.forward-leave-to { opacity:0; transform:translateX(-70%) rotate(-18deg) rotateY(30deg) }
  .forward-leave-active,.back-leave-active { pointer-events:none }
}
</style>
