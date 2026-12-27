<template>
  <section ref="stage" class="gallery" :aria-label="$t('home.gallery')" @pointermove="pointer" @pointerleave="resetPan"
    @touchstart.passive="startSwipe" @touchend.passive="endSwipe" @touchcancel="swipe = null">
    <div class="scene" aria-hidden="true">
      <div v-if="current" class="ambient" :style="{backgroundImage: 'url(' + JSON.stringify(backgroundUrl(current.source)) + ')'}"></div>
      <div class="lens">
        <img v-if="current" ref="picture" :src="backgroundUrl(current.source)" fetchpriority="high"
          alt="" :style="backgroundStyle(current)" :data-source="current.source"
          @load="reveal(true)" @error="skipBroken($event.target.dataset.source)" />
        <div class="tiles" ref="mosaic">
          <i v-for="n in 36" :key="n"><canvas width="0" height="0"></canvas></i>
        </div>
      </div>
    </div>
    <canvas class="fireflies" aria-hidden="true" ref="dust"></canvas>
    <div class="intro">
      <h1 :aria-label="$t('home.heroTitle')">
        <span v-for="(ch,i) in $t('home.heroTitle')" :key="i" aria-hidden="true">{{ ch }}</span>
        <svg class="ink-line" viewBox="0 0 530 42" aria-hidden="true">
          <path d="M4 34Q206 -2 519 11Q314 8 103 29" pathLength="1"/>
        </svg>
      </h1>
      <p>{{ $t('home.heroDesc') }}</p>
      <div class="actions">
        <router-link to="/articles">
          <svg viewBox="0 0 24 24"><path d="M12 6Q8 3 2 5v14q6-2 10 1 4-3 10-1V5q-6-2-10 1v14"/></svg>
          {{ $t('home.readArticles') }}
        </router-link>
        <button type="button" :disabled="busy || !total" :aria-busy="busy" @click="readRandom">
          <svg viewBox="0 0 24 24"><path d="M3 6h2c6 0 8 12 14 12h2m-3-3 3 3-3 3M3 18h2c2 0 3.5-1.5 5-3.5m4-5C15.5 7.5 17 6 19 6h2m-3-3 3 3-3 3"/></svg>
          {{ busy ? $t('article.loading') : $t('home.randomRead') }}
        </button>
      </div>
    </div>
    <div class="hero-foot">
      <slot />
      <button class="down" :aria-label="$t('home.readArticles')" @click="$emit('browse')">
        <svg viewBox="0 0 24 36"><rect x="4" y="1" width="16" height="24" rx="8"/><path d="M12 7v4m-5 19 5 4 5-4"/></svg>
      </button>
      <div v-if="images.length > 1" class="controls" :class="{ paused }">
      <button type="button" :aria-label="$t('home.prevImage')" @click="move(-1)">
        <svg viewBox="0 0 24 24"><path d="m15 5-7 7 7 7"/></svg>
      </button>
      <button type="button" class="dots" :aria-label="pauseLabel" :title="pauseLabel" @click="togglePause">
        <span v-for="i in 3" :key="i" :class="{ lit: i === index % 3 + 1 }"></span>
      </button>
      <button type="button" :aria-label="$t('home.nextImage')" @click="move(1)">
        <svg viewBox="0 0 24 24"><path d="m9 5 7 7-7 7"/></svg>
      </button>
    </div>
    </div>
  </section>
</template>

<script setup>
import { computed, ref, onActivated, onDeactivated, onBeforeUnmount, onMounted } from 'vue'
import { backgroundUrl, backgroundStyle, defaultGallery } from '../utils/homeBackgrounds'
import { useGalleryMotion } from '../composables/useGalleryMotion'
import { useRouter } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import request from '../utils/request'

const props = defineProps({ total: { type: Number, required: true } })
const router = useRouter()
const { t } = useI18n()
const busy = ref(false)

const images = ref([])
const index = ref(0)
const current = computed(() => images.value[index.value])
defineEmits(['browse'])
const { stage, picture, mosaic, dust, pointer, resetPan, reveal } = useGalleryMotion()
const motion = window.matchMedia('(prefers-reduced-motion: reduce)')
const paused = ref(motion.matches)
const pauseLabel = computed(() => t(paused.value ? 'home.playGallery' : 'home.pauseGallery'))
let seconds = 12
let timer
let active = false
let sequence = 0
let target = 0

let swipe = null
function startSwipe(e) {
  swipe = e.touches.length === 1 && !e.target.closest('a,button') ? e.touches[0] : null
}
function endSwipe(e) {
  if (!swipe || images.value.length < 2) return
  const dx = e.changedTouches[0].clientX - swipe.clientX
  const dy = e.changedTouches[0].clientY - swipe.clientY
  swipe = null
  if (Math.abs(dx) > Math.max(50, 2 * Math.abs(dy))) move(dx < 0 ? 1 : -1)
}

function schedule() {
  clearTimeout(timer)
  if (active && !document.hidden && !paused.value && images.value.length > 1) {
    timer = setTimeout(() => {
      const step = 1 + Math.floor(Math.random() * (images.value.length - 1))
      move(step)
    }, seconds * 1000)
  }
}

function togglePause() {
  paused.value = !paused.value
  schedule()
}

function resetMotion() {
  paused.value = motion.matches
  schedule()
}

async function move(step) {
  clearTimeout(timer)
  const id = ++sequence
  target = (target + step + images.value.length) % images.value.length
  const next = images.value[target]
  const img = new Image()
  img.src = backgroundUrl(next.source)
  try {
    await img.decode()
  } catch {
    if (id === sequence) skipBroken(next.source)
    return
  }
  if (id !== sequence) return
  if (index.value !== target) reveal(false, Math.sign(step))
  index.value = target
  schedule()
}

function skipBroken(source) {
  const previous = current.value
  images.value = images.value.filter(image => image.source !== source)
  index.value = target = Math.max(0, images.value.indexOf(previous))
  schedule()
}

async function activate() {
  if (active) return
  active = true
  const id = ++sequence
  document.addEventListener('visibilitychange', schedule)
  motion.addEventListener('change', resetMotion)
  try {
    const config = defaultGallery()
    if (id !== sequence) return
    const prev = current.value?.source
    seconds = config.seconds
    images.value = config.images.filter(image => image.enabled && backgroundUrl(image.source))
    index.value = target = Math.max(0, images.value.findIndex(image => image.source === prev))
  } catch {
    // A network error must not re-enable a gallery the owner disabled.
    // Keep the last good set (or the plain background on first load).
  } finally {
    if (id === sequence) schedule()
  }
}
function deactivate() {
  active = false
  sequence++
  target = index.value
  clearTimeout(timer)
  document.removeEventListener('visibilitychange', schedule)
  motion.removeEventListener('change', resetMotion)
}
onMounted(activate)
onActivated(activate)
onDeactivated(deactivate)
onBeforeUnmount(deactivate)

async function readRandom() {
  if (busy.value || !props.total) return
  busy.value = true
  try {
    // size=1 makes the page number the article's offset in the full published list.
    const page = Math.floor(Math.random() * props.total)
    const data = await request.get('/api/articles', { params: { page, size: 1, sort: 'latest' } })
    const article = data.content?.[0]
    if (!article) return ElMessage.info(t('home.noArticles'))
    await router.push({ name: 'ArticleDetail', params: { slug: article.slug || article.id } })
  } catch {
    ElMessage.warning(t('home.randomError'))
  } finally {
    busy.value = false
  }
}
</script>

<style scoped>
@font-face {
  font-family: RainBrush;
  src: url(../assets/lettering/RainBrush.woff2) format('woff2');
  font-display: swap;
}
.gallery {
  position: relative;
  --hero-height: clamp(490px, 62svh, 780px);
  height: var(--hero-height);
  color: #fff;
}
.scene, .lens, .scene::after, .tiles, .fireflies { position: absolute; inset: 0; }
.scene, .fireflies { position: fixed; pointer-events: none; }
.scene { background: #0b2834; overflow: hidden; }
.ambient {
  position: absolute;
  inset: -35px;
  background: center / cover;
  filter: blur(24px) saturate(1.3);
  opacity: .74;
}
.lens {
  inset: -14px -14px auto;
  height: calc(var(--hero-height) * 1.16 + 28px);
  background: #0b2834;
  mask-image: linear-gradient(#000 74%,transparent);
}
.scene img {
  position: absolute;
  left: 50%;
  translate: -50% 0;
  width: var(--image-width);
  max-width: none;
  height: 100%;
  object-fit: cover;
  object-position: var(--focus,50% 50%);
  transform: scaleX(var(--image-direction));
}
.scene::after {
  content: '';
  box-shadow: inset 0 0 0 100vmax rgb(3 19 32 / var(--shade, 0));
  background:
    linear-gradient(180deg,#031321a6,transparent 23%,transparent 40%,#03152860 62%,#0315288f),
    linear-gradient(90deg,#051b2a85 0%,#051b2a99 26%,#051b2a52 50%,transparent 72%);
}
.tiles { display: grid; grid-template-columns: repeat(6,1fr); grid-template-rows: repeat(6,1fr); perspective: 1150px; visibility: hidden; }
.tiles i { min-width: 0; min-height: 0; }
.tiles canvas, .fireflies { display: block; width: 100%; height: 100%; pointer-events: none; }
.intro, .hero-foot {
  width: min(var(--measure), 100% - var(--gutter) * 2);
  margin-inline: auto;
  position: absolute;
  inset-inline: 0;
}
.intro {
  top: 53%;
  translate: 0 -50%;
  pointer-events: none;
  /* Keep the heading clear of subjects near the centre on wide monitors. */
  width: min(clamp(var(--measure), 80vw, 1760px), 100% - var(--gutter) * 2);
}
h1 {
  font: 400 clamp(48px, 5.7vw, 96px)/1.22 RainBrush, 'STKaiti', 'KaiTi', serif;
  letter-spacing: .02em;
  color: #fff;
  position: relative;
  width: fit-content;
  text-shadow: 0 4px 24px #05192d42;
  margin-left: -.06em;
}
h1 span { display: inline-block; white-space: pre; }
.ink-line { position: absolute; left: 1%; bottom: -.19em; width: 96%; height: .4em; overflow: visible; }
.ink-line path { fill: none; stroke: #ffd6b1; stroke-width: 1.75; stroke-dasharray: 1; stroke-linecap: round; }
p { font-size: clamp(15px,1.3vw,20px); font-weight: 400; margin: 1.5rem 0 2rem 4px; letter-spacing: .05em; text-shadow: 0 1px 10px #061929; }
.actions, .actions > *, .controls, .controls button, .hero-foot { display: flex; align-items: center; }
.actions { gap: 14px; width: fit-content; pointer-events: auto; }
.actions > * {
  line-height: 1.3;
  font-family: inherit;
  font-size: 15px;
  font-weight: 600;
  text-decoration: none;
  color: white;
  cursor: pointer;
  height: 48px;
  gap: 10px;
  padding-inline: 24px;
  border-radius: 30px;
  background: #0e213450;
  border: 1px solid #ffffff83;
  backdrop-filter: blur(12px);
  transition: transform .35s, background .25s, box-shadow .25s;
}
.gallery .actions a { color: #102c3a !important; background: #fff; }
.actions > *:hover { transform: translateY(-3px); box-shadow: 0 6px 20px #05152037; background: #133849aa; }
.gallery .actions a:hover { background: #fff1de; }
button:disabled { opacity: .6; cursor: default; }
svg:not(.ink-line) { width: 18px; fill: none; stroke: currentColor; stroke-width: 1.8; stroke-linecap: round; stroke-linejoin: round; }
.hero-foot { bottom: 4%; justify-content: space-between; }
.controls {
  margin-left: auto;
  padding: 2px;
  border-radius: 30px;
  border: 1px solid #ffffff55;
  background: #09233248;
  backdrop-filter: blur(16px);
}
.controls button, .down {
  width: 42px;
  height: 40px;
  justify-content: center;
  border: none;
  background: none;
  color: inherit;
  border-radius: 24px;
  cursor: pointer;
}
.down { position: absolute; left: calc(50% - 21px); opacity: .85; }
.down svg { stroke-width: 1.35; width: 23px; }
.controls .dots { gap: 7px; width: 48px; }
.dots span { width: 5px; height: 5px; border-radius: 50%; background: #ffffff91; transition: background .35s, box-shadow .35s; }
.dots .lit { background: white; box-shadow: 0 0 7px white; }
.controls button:hover { background: #ffffff24; }
.gallery :focus-visible { outline: 3px solid #6ddcff; outline-offset: 3px; }
@media (prefers-reduced-motion: no-preference) {
  .controls:not(.paused) .dots span, .down svg { animation: float-dot 2.2s ease-in-out infinite; }
  .controls:not(.paused) .dots span:nth-child(2) { animation-delay: .18s; }
  .controls:not(.paused) .dots span:nth-child(3) { animation-delay: .36s; }
  @keyframes float-dot { 0%, 50%, 100% { transform: none; } 25% { transform: translateY(-3px); } }
}
@media (prefers-reduced-motion: reduce), (max-width: 768px) {
  .tiles { display: none; }
  .lens { inset: 0 0 auto; height: calc(var(--hero-height) * 1.16); }
}
@media (max-width: 768px) {
  .gallery { --hero-height: clamp(470px, 68svh, 640px); touch-action: pan-y pinch-zoom; }
  .lens { height: var(--hero-height); background: none; mask-image: none; }
  .scene img { transform: none; height: var(--mobile-height,69%); object-position: var(--mobile-focus); mask-image: linear-gradient(0deg,transparent,#000 33%); }
  .scene img[data-source="builtin:10-surprise"] { height:min(58vw,57%); }
  .scene::after { background: linear-gradient(0deg,#081e2a91 0%,#0b2636bd 53%,transparent 79%,#05152599); }
  .intro { top: auto; bottom: 20%; translate: none; text-align: center; }
  h1 { font-size: clamp(33px,10.8vw,66px); margin: auto; }
  p { font-size: clamp(12px,3.2vw,15px); margin: 16px 0 22px; letter-spacing: .02em; }
  .actions { margin: auto; gap: 10px; }
  .actions > * { padding-inline: 16px; height: 43px; gap: 6px; font-size: 13px; }
  .hero-foot { bottom: 4%; }
  .down { display: none; }
  .controls { padding: 0; }
  .controls button { width: 34px; height: 40px; }
}
</style>
