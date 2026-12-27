<template>
  <Transition name="dock">
    <aside v-if="show" class="floating-player" :class="{ playing:isPlaying }"
      :aria-label="$t('music.title')" @keydown.stop>
      <div class="fp-landscape" aria-hidden="true">
        <svg viewBox="0 0 1440 98" preserveAspectRatio="none">
          <defs>
            <linearGradient id="quay-night" x2="0" y2="1">
              <stop stop-color="#234657"/><stop offset=".48" stop-color="#112a3d"/><stop offset="1" stop-color="#091c30"/>
            </linearGradient>
          </defs>
          <path fill="#315665" stroke="#b4c6b7" d="M-2 27L30 22L62 24L91 20L176 26L205 23L222 25L261 17L309 22L348 18L462 30L546 24L576 27L678 24L738 28L815 24L923 28L1050 14L1153 24L1180 22L1229 25L1295 12L1340 22L1380 20L1442 26V102H-2Z"/>
          <path fill="url(#quay-night)" stroke="#f1ce92" stroke-width="1.1" d="M-2 34Q44 29 82 15T152 18Q188 31 247 29T363 25Q439 36 500 34C621 30 685 25 758 29S897 35 950 31Q1048 21 1118 29T1231 24C1257 23 1268 7 1299 7S1345 26 1375 27L1442 32V102H-2Z"/>
        </svg>
        <div class="fp-scenery"><i class="fp-pagoda"></i><i class="fp-moon"></i></div>
      </div>
      <input class="fp-rail" type="range" min="0" max="100" step=".1" :value="percent" :disabled="!duration"
        :aria-label="$t('home.progress')" :aria-valuetext="formatTime(time)"
        v-on="seekEvents">
      <div ref="track" class="fp-track" aria-hidden="true"><span class="fp-boat"></span></div>
      <div class="fp-inner">
        <router-link class="fp-disc" to="/music" :aria-label="$t('home.openMusic')">
          <img :src="currentSong.coverUrl && !broken ? currentSong.coverUrl : fallback" alt="" @error="broken=true">
        </router-link>
        <router-link to="/music" class="fp-middle" :title="currentSong.name">
          <strong>{{ currentSong.name }}</strong><small>{{ currentSong.artist }}</small>
        </router-link>
        <div class="fp-line">
          <span class="fp-beat" aria-hidden="true"><i v-for="(bar,i) in bars" :key="i" :style="bar"/></span>
          <span :key="line" class="verse" :title="line">{{ line }}</span>
          <span class="fp-beat" aria-hidden="true"><i v-for="(bar,i) in bars" :key="i" :style="bar"/></span>
        </div>
        <div class="fp-clock" :title="estimated ? $t('music.approximate') : ''">
          <time>{{ estimated ? '≈ ' : '' }}{{ formatTime(time) }}</time><span> / </span>{{ formatTime(duration) }}
        </div>
        <div class="fp-controls">
          <button :aria-label="$t('home.prevTrack')" :disabled="playlist.length<2" @click="prev">
            <svg viewBox="0 0 24 24"><path d="M4 4h3v16H4zm16 0L8 12l12 8Z"/></svg>
          </button>
          <button class="fp-btn-play" :aria-label="$t(engaged?'home.pauseTrack':'home.playTrack')" @click="togglePlay">
            <svg viewBox="0 0 24 24"><path :d="engaged?'M5 4h5v16H5zm9 0h5v16h-5Z':'M6 3v18l15-9Z'"/></svg>
          </button>
          <button :aria-label="$t('home.nextTrack')" :disabled="playlist.length<2" @click="next">
            <svg viewBox="0 0 24 24"><path d="M17 4h3v16h-3zM4 4l12 8-12 8Z"/></svg>
          </button>
        </div>
      </div>
    </aside>
  </Transition>
  <Teleport to="body">
    <div v-if="nativeVisible" class="native-backdrop" @click.self="showNative(false)" @keydown.esc="showNative(false)">
      <button autofocus @click="showNative(false)" :aria-label="$t('common.close')">×</button>
    </div>
  </Teleport>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch, watchPostEffect } from 'vue'
import { useRoute } from 'vue-router'
import { useI18n } from 'vue-i18n'
import { useMusicPlayer } from '../composables/useMusicPlayer'
import { useMusicSeek } from '../composables/useMusicSeek'
import fallback from '../assets/covers/fantasy-3.webp'
const { t } = useI18n()
const route = useRoute()
const { started, currentSong, playlist, isPlaying, engaged, pending, currentLyric, duration,
  togglePlay, next, prev, initialize, formatTime, estimated, problem, nativeVisible, showNative, playbackTime } = useMusicPlayer()
const { percent, time, dragging, seekEvents, cancel } = useMusicSeek()
const show = computed(() => !!currentSong.value && started.value && route.name !== 'Music')
const track = ref(null)

// Keep the native range for input and accessibility, but draw at subpixel precision.
watchPostEffect(onCleanup => {
  const el = track.value
  if (!el) return
  const length = duration.value
  if (!length || !isPlaying.value || dragging.value) {
    el.style.setProperty('--position', percent.value / 100)
    return
  }
  let frame
  function paint() {
    const ratio = Math.min(1, Math.max(0, playbackTime() / length))
    el.style.setProperty('--position', ratio)
    frame = requestAnimationFrame(paint)
  }
  frame = requestAnimationFrame(paint)
  onCleanup(() => cancelAnimationFrame(frame))
})
const broken = ref(false)
// Decorative pulse, with different periods to avoid a uniform wave.
const bars = [7, 14, 23, 12, 30, 39, 19, 34, 24, 12, 18, 8].map((height, i) => ({
  '--peak': height + 'px',
  '--period': (760 + i * 137 % 420) + 'ms',
  '--phase': (-i * 203) + 'ms'
}))
const line = computed(() => problem.value || (pending.value ? t('music.buffering') :
  currentLyric.value || currentSong.value?.name))
watch(currentSong, () => { broken.value = false })
watch(show, cancel)
onMounted(initialize)
onUnmounted(() => showNative(false))
</script>

<style scoped>
.floating-player {
  --base:82px;
  position:fixed; inset:auto 0 0; z-index:95; isolation:isolate;
  padding-bottom:env(safe-area-inset-bottom); color:#fff6e5; user-select:none;
}
.fp-landscape { position:absolute; z-index:-1; inset:-23px 0 0; pointer-events:none; filter:drop-shadow(0 -4px 8px #06142336) }
.fp-landscape svg { position:absolute; width:100%; height:calc(100% - env(safe-area-inset-bottom)); top:0; left:0 }
.fp-landscape::after { content:''; position:absolute; inset:auto 0 0; height:calc(6px + env(safe-area-inset-bottom)); background:#091c30 }
.fp-scenery { position:relative; width:min(100%,1720px); margin:auto; height:100% }
.fp-scenery i {
  position:absolute; transform:translateX(-50%); background:center/contain no-repeat; top:1px;
  mask-image:linear-gradient(to right,transparent,#000 27% 70%,transparent),linear-gradient(#000 34%,#000a 62%,transparent 96%);
  mask-composite:intersect;
}
.fp-scenery .fp-pagoda { left:25.5%; width:clamp(165px,16vw,236px); aspect-ratio:248/94; background-image:url('../assets/realm/lantern-quay.svg') }
.fp-scenery .fp-moon { left:71%; width:clamp(174px,17vw,260px); aspect-ratio:3; background-image:url('../assets/realm/paper-skyline.webp') }
.fp-inner {
  height:var(--base); width:min(100%,1720px); margin:auto; padding:0 clamp(28px,4.2vw,76px) 8px; display:grid;
  grid-template-rows:minmax(0,1fr); grid-template-columns:84px minmax(0,1fr) auto auto; position:relative; align-items:center; gap:18px;
}
.fp-disc {
  --rim:#f0bf7e; width:100%; aspect-ratio:1; display:grid; place-items:center; border-radius:50%; align-self:end;
  position:relative; isolation:isolate; bottom:11px; background:
    radial-gradient(circle,transparent 46%,#0005 47%,transparent 50% 61%,#070a11 63% 65%,#b28655 66%,#2d2223 67%,#161619 69%),
    repeating-radial-gradient(circle,#fff2 0 .55px,transparent 1px 2.4px),
    conic-gradient(from 18deg,#0e101a,#525260 15%,#090a11 25% 37%,#252535 44%,#0b0e16 50%,#565767 65%,#090914 75% 85%,#282b39 94%,#080a0f);
  box-shadow:0 0 0 2px #221e23,0 0 0 4px var(--rim),0 0 0 7px #122435,0 7px 13px #030c18aa;
}
.fp-disc img { width:62%; aspect-ratio:1; object-fit:cover; border-radius:50%; box-shadow:0 0 0 1px #ffd3a0bb }
.fp-disc::after { content:''; position:absolute; width:9%; height:9%; border-radius:50%; background:linear-gradient(135deg,#fffbd4,#b67435); box-shadow:0 0 0 2px #231719 }
.fp-middle { min-width:0; color:inherit!important; text-decoration:none; text-shadow:0 1px 4px #020c1b }
.fp-middle > *, .verse { display:block; text-overflow:ellipsis; white-space:nowrap; overflow:hidden }
.fp-middle strong { font-size:16px; letter-spacing:.03em }
.fp-middle small { color:#dbd6cf; font-size:12px; margin-top:4px }
.fp-line {
  min-width:0; display:flex; gap:clamp(12px,1.5vw,28px); justify-content:center; align-items:center;
  color:#fff1d7; font-size:clamp(16px,1.18vw,20px); font-weight:500; letter-spacing:.055em;
  text-shadow:0 1px 5px #070e1e; line-height:1.5;
}
.fp-beat { flex:none; display:flex; align-items:center; gap:3px; height:40px }
.fp-beat:last-child { transform:scaleX(-1) }
.fp-beat i {
  width:3px; border-radius:2px; height:var(--peak); background:linear-gradient(#fff2ab 0%,#ffb135 42%,#ff584a 77%,#ff6097);
  box-shadow:0 0 8px #ff8c3066; transform:scaleY(.67);
}
.fp-beat i:nth-child(3n+1) { background:linear-gradient(#ffcd70,#ff6265 73%,#ff759a) }
.floating-player:not(.playing) .fp-beat i { height:4px; box-shadow:none; opacity:.78 }
.fp-clock { color:#b7c5d1; font:13px/1.4 'Segoe UI',sans-serif; font-variant-numeric:tabular-nums; white-space:nowrap; text-shadow:0 1px 4px #041328 }
.fp-clock time { color:#ffdea1 }
.fp-clock span { margin:0 4px; opacity:.6 }
.fp-controls { display:flex; align-items:center; gap:13px }
button {
  display:grid; place-items:center; background:none; color:inherit; cursor:pointer; border:none;
  height:44px; width:36px; padding:0;
}
button svg { width:21px; fill:currentColor }
button:disabled { opacity:.45; cursor:default }
.fp-btn-play {
  position:relative; bottom:10px; width:58px; height:58px; border-radius:50%; color:#301d21;
  background:radial-gradient(circle at 37% 22%,#fff6ce,#ffd18b 50%,#ff9768);
  border:1px solid #fff1c3; box-shadow:inset 0 -3px 0 #e39359,0 0 0 4px #122539,0 0 0 5px #deaf72,0 0 0 9px #112637,0 6px 18px #0009;
}
.fp-btn-play svg { width:26px }
button:not(:disabled):hover { filter:brightness(1.13) }
.fp-rail,.fp-track {
  --boat-width:28px;
  position:absolute; z-index:2; inset:auto 0 env(safe-area-inset-bottom); width:100%; height:22px; padding:0; margin:0;
}
.fp-rail { cursor:pointer; appearance:none; background:transparent; border:0 }
.fp-rail::-webkit-slider-thumb { appearance:none; width:var(--boat-width); height:20px; background:transparent }
.fp-rail::-moz-range-thumb { width:var(--boat-width); height:20px; border:none; background:transparent }
.fp-track {
  --position:0;
  pointer-events:none; overflow:clip;
  background:linear-gradient(90deg,#ff6081 calc(var(--boat-width) / 2),#577081 0) center bottom 6px/100% 3px no-repeat;
}
.fp-track::before {
  content:''; position:absolute; inset:auto calc(var(--boat-width) / 2) 6px; height:3px;
  background:linear-gradient(90deg,#ff6081,#ffae39); transform-origin:left; transform:scaleX(var(--position));
}
.fp-boat {
  display:block; width:calc(100% - var(--boat-width)); height:100%;
  transform:translateX(calc(100% * var(--position)));
}
.fp-boat::before {
  content:''; display:block; width:var(--boat-width); height:100%; filter:drop-shadow(0 0 3px #ff983b9e);
  background:url('../assets/realm/paper-boat.svg') center / var(--boat-width) 20px no-repeat;
}
.fp-rail:hover + .fp-track .fp-boat::before { filter:drop-shadow(0 0 5px #ffa349) brightness(1.15) }
.fp-rail:disabled { cursor:default }
@media(prefers-reduced-motion:no-preference) {
  .fp-disc img { animation:turn 15s linear infinite paused }
  .playing .fp-disc img { animation-play-state:running }
  .playing .fp-beat i { animation:pulse var(--period) ease-in-out infinite; animation-delay:var(--phase) }
  .verse { animation:lineIn .28s ease-out }
  .dock-enter-active,.dock-leave-active { transition:opacity .22s,translate .26s }
  .dock-enter-from,.dock-leave-to { opacity:0; translate:0 12px }
  .fp-btn-play { transition:translate .18s ease }
  .fp-btn-play:hover { translate:0 -2px }
  .fp-btn-play:active { translate:0 1px }
  @keyframes turn { to { transform:rotate(360deg) } }
  @keyframes pulse { 0%,100% { transform:scaleY(.3) } 22% { transform:scaleY(1) } 48% { transform:scaleY(.45) } 74% { transform:scaleY(.78) } }
  @keyframes lineIn { from { transform:translateY(22%); opacity:.2 } }
}
@media(min-width:1001px) {
  .fp-line { position:absolute; left:50%; transform:translateX(-50%); width:37% }
  .fp-middle { max-width:min(190px,calc(19vw - 98px)) }
}
@media(max-width:1200px) {
  .fp-inner { padding-inline:28px; gap:14px }
  .fp-controls { gap:9px }
  .fp-beat { gap:2px }
  .fp-scenery .fp-pagoda { left:27%; width:14vw }
  .fp-scenery .fp-moon { left:69%; top:3px; width:15.5vw }
}
@media(max-width:1000px) {
  .fp-inner { padding-inline:19px; grid-template-columns:76px minmax(0,1fr) minmax(0,2fr) auto auto; gap:12px }
  .fp-scenery .fp-pagoda { display:none }
  .fp-scenery .fp-moon { top:-1px; left:24%; width:152px; mask-image:linear-gradient(to right,transparent,#000 30% 70%,transparent),linear-gradient(#000 30%,transparent 87%) }
  .fp-beat:last-child { display:none }
  .fp-middle { max-width:100% }
  .fp-clock { font-size:12px }
  .fp-controls { gap:5px }
  .fp-btn-play { width:52px; height:52px }
}
@media(max-width:820px) {
  .fp-inner { grid-template-columns:68px minmax(0,1fr) minmax(0,2fr) auto }
  .fp-clock { display:none }
}
@media(max-width:680px) {
  .floating-player { --base:70px }
  .fp-inner { grid-template-columns:56px minmax(0,1fr) auto; grid-template-rows:1fr 1fr; gap:0 12px; padding:0 12px 10px 16px }
  .fp-disc,.fp-controls { grid-row:1/3 }
  .fp-disc { bottom:9px; width:58px }
  .fp-landscape { top:-13px }
  .fp-rail,.fp-track { --boat-width:22px; height:20px }
  .fp-scenery .fp-moon { left:47%; width:124px; top:-3px; mask-image:linear-gradient(to right,transparent,#000 35% 65%,transparent),linear-gradient(#000 20%,transparent 80%); mask-composite:intersect }
  .fp-controls { grid-column:3; gap:5px }
  .fp-middle,.fp-line { grid-column:2; font-size:12px; max-width:100% }
  .fp-middle { align-self:end; display:flex; align-items:baseline; gap:8px }
  .fp-middle strong { font-size:14px }
  .fp-line { align-self:start; justify-content:start; margin-top:0; gap:7px; letter-spacing:0 }
  .fp-beat { height:19px; gap:1.5px }
  .fp-beat i { width:2.5px; height:min(var(--peak),19px) }
  .fp-beat i:nth-child(even) { display:none }
  .fp-btn-play { width:44px; height:44px; bottom:7px }
  .fp-btn-play svg { width:21px }
  button { width:30px }
  button svg { width:18px }
}
@media(max-width:450px) { .fp-middle small { display:none } }
@media(max-width:355px) {
  .fp-inner { padding-inline:11px; gap:0 9px; grid-template-columns:48px minmax(0,1fr) auto }
  .fp-disc { width:48px; bottom:12px }
  .fp-btn-play { width:40px; height:40px }
}

@media print { .floating-player { display:none } }
.native-backdrop { position:fixed; inset:0; z-index:100020; background:#07101cd6; backdrop-filter:blur(12px) }
.native-backdrop button { position:absolute; right:4%; top:3%; color:white; font-size:34px; width:44px }
:global(.music-native-frame) { position:fixed; border:none; z-index:100021; width:min(92vw,960px,130svh); aspect-ratio:16/9; height:auto; top:50%; left:50%; transform:translate(-50%,-50%); border-radius:14px }
</style>
