<template>
  <section class="record" :class="{ playing: isPlaying }" :aria-label="$t('music.title')" @keydown.stop>
    <router-link class="deck-link" to="/music" :aria-label="$t('home.openMusic')">
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M2 10v5m5-10v14m5-17v20m5-16v12m5-9v6"/></svg>
      {{ $t('music.title') }}
      <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8"><path d="M5 19 19 5M5 5h14v14"/></svg>
    </router-link>
    <div class="turntable">
      <router-link to="/music" class="disc" :aria-label="$t('home.openMusic')">
        <span class="label">
          <img v-if="song?.coverUrl && !broken" :src="song.coverUrl" alt="" loading="lazy" @error="broken = true"/>
        </span>
      </router-link>
      <svg class="arm" viewBox="0 0 44 98" aria-hidden="true">
        <path d="M32 13v43L14 82" stroke="#1a1218" stroke-width="7" fill="none"/>
        <path d="M32 13v43L14 82" stroke="#f4d0a2" stroke-width="4" fill="none"/>
        <circle cx="32" cy="13" r="10" fill="#282332" stroke="#fcd9ab" stroke-width="2"/>
        <circle cx="32" cy="13" r="4" fill="#ebbd84"/>
        <path d="m18 74-9 14" stroke="#ffdcb6" stroke-width="10"/>
      </svg>
    </div>
    <div class="track" aria-live="polite">
      <router-link to="/music" :title="song?.name">{{ song?.name || $t(isLoading ? 'music.connecting' : 'music.noSongs') }}</router-link>
      <span v-if="song">{{ song.artist }}</span>
      <div v-if="song" class="transport">
        <button :aria-label="$t('home.prevTrack')" @click="prev" :disabled="playlist.length < 2"><svg viewBox="0 0 24 24"><path d="M4 4h3v16H4zm16 0L8 12l12 8Z"/></svg></button>
        <button class="play" :aria-label="$t(engaged ? 'home.pauseTrack' : 'home.playTrack')" @click="togglePlay">
          <svg viewBox="0 0 24 24"><path :d="engaged ? 'M5 4h5v16H5zm9 0h5v16h-5Z' : 'M6 3v18l15-9Z'"/></svg>
        </button>
        <button :aria-label="$t('home.nextTrack')" @click="next" :disabled="playlist.length < 2"><svg viewBox="0 0 24 24"><path d="M17 4h3v16h-3zM4 4l12 8-12 8Z"/></svg></button>
      </div>
      <router-link v-else class="empty-link" to="/music">{{ $t('music.playlist') }} ↗</router-link>
    </div>
    <div v-if="song" class="timeline">
      {{ estimated ? '≈ ' : '' }}{{ formatTime(time) }}
      <input type="range" min="0" max="100" step=".1" :value="percent" :disabled="!duration"
        :style="{ '--pos': percent+'%' }" :aria-label="$t('home.progress')" :aria-valuetext="formatTime(time)" v-on="seekEvents">
      {{ formatTime(duration) }}
    </div>
  </section>
</template>
<script setup>
import { onMounted, ref, watch } from 'vue'
import { useMusicPlayer } from '../composables/useMusicPlayer'
const { currentSong: song, playlist, initialize, isPlaying, estimated, engaged, isLoading, next, prev, togglePlay, duration, formatTime } = useMusicPlayer()
import { useMusicSeek } from '../composables/useMusicSeek'
const { percent, time, seekEvents } = useMusicSeek()
const broken = ref(false)
watch(() => song.value?.coverUrl, () => { broken.value = false })
onMounted(initialize)
</script>
<style scoped>
.record {
  display:grid; grid-template-columns:44% minmax(0,1fr); gap:15px 8px; align-items:center;
  position:relative; padding:17px 6% 19px; border-radius:22px; border:1px solid #ffede239;
  background:radial-gradient(ellipse at 20% 100%,#bc6c5477,transparent 73%),linear-gradient(130deg,#604658d6,#1d2038d9);
  backdrop-filter:blur(22px); color:#fff5ea; box-shadow:var(--lift);
}
a { color:inherit!important; text-decoration:none }
.deck-link,.timeline { grid-column:1/-1; display:flex; align-items:center; gap:10px }
.deck-link { font-weight:600; letter-spacing:.05em }
.deck-link svg { width:18px; color:#ffdbaf; stroke-linecap:round }
.deck-link svg:last-child { margin-left:auto }
.turntable { position:relative }
.disc { display:grid; place-items:center; width:93%; aspect-ratio:1; border-radius:50%;
  box-shadow:0 8px 14px #0b051952, inset 0 0 0 2px #0a0c11,inset 0 0 0 3px #ffffff32;
  background:repeating-radial-gradient(circle,#0000 0 2px,#ffffff13 2px 3px),
    conic-gradient(from 30deg,#0c0e19,#414253 14%,#10121d 21%,#0b0c11 48%,#444554 61%,#14131e 70%,#0c0e19);
}
.label { width:52%; aspect-ratio:1; display:grid; place-items:center; border-radius:50%; overflow:hidden; position:relative;
  background:radial-gradient(circle at 66% 34%,#ffedaf 0 12%,transparent 13%),linear-gradient(155deg,transparent 57%,#664359 58% 70%,#372c49 71%),linear-gradient(#f29375,#ffdda0) }
.label img { width:100%; height:100%; position:absolute; object-fit:cover }
.label::after { content:''; width:12%; aspect-ratio:1; border-radius:50%; background:#1b1423; box-shadow:0 0 0 3px #f3d6bd99; z-index:1 }
.arm { position:absolute; top:0; right:-2%; width:33%; transform-origin:73% 13%; transform:rotate(-15deg); filter:drop-shadow(0 3px 2px #0006); pointer-events:none }
.playing .arm { transform:rotate(12deg) }
.track { min-width:0; padding-left:4px }
.track a,.track span { display:block; overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
.track a { font-size:17px; font-weight:600 }
.track span { font-size:13px; color:#f3d8cd; margin:3px 0 12px }
.track .empty-link { font-size:13px; color:#ffdbaf!important; margin-top:12px }
.transport { display:flex; align-items:center; justify-content:space-between; max-width:132px }
button { width:32px; height:36px; border:none; background:none; color:inherit; cursor:pointer; display:grid; place-items:center }
button:disabled { opacity:.45; cursor:default }
button svg { width:19px; fill:currentColor }
.play { border-radius:50%; background:#ffe0bb; color:#402637; width:38px; height:38px }
button:hover { filter:brightness(1.2) }
.timeline { font-size:11px; font-variant-numeric:tabular-nums; color:#f3ddd0 }
input { flex:1; min-width:0; cursor:pointer; height:18px; appearance:none; background:linear-gradient(90deg,#ffdaac var(--pos),#ffffff40 var(--pos)) center / 100% 3px no-repeat }
input::-webkit-slider-thumb { appearance:none; width:10px; height:10px; border-radius:50%; background:#ffdfba }
@media (prefers-reduced-motion:no-preference) {
  .disc { animation:spin 13s linear infinite paused }
  .playing .disc { animation-play-state:running }
  .arm { transition:transform .55s }
  @keyframes spin { to { transform:rotate(360deg) } }
}
</style>
