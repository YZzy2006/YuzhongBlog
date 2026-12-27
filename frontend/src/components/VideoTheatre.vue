<template>
  <section id="video-theatre" class="theatre" aria-labelledby="cinema-title">
    <header>
      <h2 id="cinema-title">{{ $t('video.title') }}</h2>
      <span v-if="videos.length" class="counter">{{ String(videos.indexOf(current)+1).padStart(2,'0') }} / {{ videos.length }}</span>
      <button v-if="failed || (!videos.length && !busy)" class="retry" @click="refresh">{{ $t('common.retry') }}</button>
    </header>
    <div v-if="current" class="screening">
      <div class="screen">
        <iframe v-if="playing" :key="current.bvid" :title="current.title"
          :src="'https://player.bilibili.com/player.html?bvid='+encodeURIComponent(current.bvid)+'&autoplay=1&muted=0&danmaku=0&high_quality=1'"
          allow="autoplay; fullscreen; picture-in-picture" allowfullscreen />
        <button v-else class="poster" @click="open(current)" :aria-label="$t('home.playTrack')+' '+current.title">
          <img :src="cover(current)" @error="fallbackCover(current)" alt="" loading="lazy">
          <svg viewBox="0 0 48 48" aria-hidden="true"><circle cx="24" cy="24" r="23"/><path d="M20 15v18l14-9Z"/></svg>
        </button>
      </div>
      <div class="queue" :aria-label="$t('video.playlist')">
        <button v-for="video in videos" :key="video.bvid" :class="{ selected:video===current }"
          :aria-pressed="video===current" :title="video.title" @click="open(video)">
          <span class="still">
            <img :src="cover(video)" alt="" loading="lazy" @error="fallbackCover(video)">
            <time v-if="video.duration">{{ formatTime(Number(video.duration)) }}</time>
          </span>
          <span class="credit"><strong>{{ video.title }}</strong><small>{{ video.author }}</small></span>
        </button>
      </div>
      <div class="caption">
        <a :href="'https://www.bilibili.com/video/'+current.bvid" target="_blank" rel="noopener noreferrer">{{ current.title }} ↗</a>
        <button v-if="playing" @click="stop" :aria-label="$t('common.close')">×</button>
      </div>
    </div>
    <div v-else class="no-video" role="status">{{ $t(busy ? 'video.connecting' : failed ? 'video.loadFailed' : 'video.noVideos') }}</div>
  </section>
</template>

<script setup>
import { reactive } from 'vue'
import { useVideoPlayer } from '../composables/useVideoPlayer'
import { useMusicPlayer } from '../composables/useMusicPlayer'
import fallback from '../assets/home/11-study.webp'
const { formatTime } = useMusicPlayer()
const { current, videos, busy, failed, playing, refresh, open, stop } = useVideoPlayer()
const broken = reactive(new Set())
function fallbackCover(video) { broken.add(video.bvid) }
function cover(video) {
  const url = video.cover
  if (!url || broken.has(video.bvid)) return fallback
  if (/^(https?:)?\/\/([\w-]+\.)*hdslb\.com\//i.test(url)) return '/api/video/cover?url='+encodeURIComponent(url)
  return url
}
</script>

<style scoped>
.theatre { margin-top:26px; scroll-margin-top:88px; padding:clamp(16px,2.4vw,34px); border-radius:26px;
  background:radial-gradient(ellipse at 12% 0,#80494155,transparent 55%),linear-gradient(120deg,#192436,#111929);
  color:#fff6ec; box-shadow:inset 0 1px 0 #fff2,0 16px 32px #09162a18 }
header,.caption { display:flex; align-items:center; gap:16px }
header { margin-bottom:18px }
h2 { margin:0; font:normal clamp(28px,3vw,38px)/1.2 SectionBrush,serif; letter-spacing:.07em; color:#fff0d7 }
.counter { color:#fbd7ac; font:13px ui-monospace,monospace; letter-spacing:.09em }
button { background:none; color:inherit; border:0; cursor:pointer; font:inherit; padding:0 }
button:focus-visible { outline:2px solid #ffdda5; outline-offset:-2px }
.screening { display:grid; grid-template-columns:minmax(0,1.9fr) minmax(280px,1fr); gap:12px 22px }
.screen { position:relative; overflow:hidden; aspect-ratio:16/9; border-radius:16px; background:#070b14 }
iframe,.poster,.poster img,.poster::before { position:absolute; inset:0; width:100%; height:100%; border:none }
img { object-fit:cover }
.poster::before { content:''; z-index:1; background:linear-gradient(#080f2212,#0b152669) }
.poster svg { position:relative; z-index:2; width:clamp(50px,5vw,78px); fill:#fff1db; transition:transform .3s }
.poster circle { fill:#0c18289e; stroke:#ffffffa8 }
.poster:hover svg { transform:scale(1.08) }
.queue { grid-column:2; grid-row:1; min-height:0; contain:size; overflow-y:auto; overscroll-behavior-y:contain; scrollbar-width:thin; scrollbar-color:#f3d4a968 transparent; padding-right:6px }
.queue button { width:100%; display:flex; text-align:left; align-items:center; gap:12px; padding:9px; border-radius:12px; border:1px solid transparent; margin-bottom:4px }
.queue button:hover { background:#ffffff0c }
.queue .selected { background:#fbc79015; border-color:#ffdaa93d; color:#ffdbad }
.still { position:relative; width:36%; flex:none; aspect-ratio:16/10; overflow:hidden; border-radius:8px }
.still img { width:100%; height:100% }
time { position:absolute; bottom:4px; right:4px; background:#060c1acc; border-radius:4px; color:white; font-size:11px; padding:1px 5px }
.credit { min-width:0 }
strong { font-size:14px; line-height:1.55; overflow-wrap:anywhere; display:-webkit-box; -webkit-line-clamp:2; -webkit-box-orient:vertical; overflow:hidden }
small,.caption a { display:block; overflow:hidden; text-overflow:ellipsis; white-space:nowrap }
small { color:#cfc8c3; margin-top:5px }
.caption { min-width:0; grid-column:1 }
.caption a { color:inherit; font-size:15px }
.caption button,.retry { margin-left:auto; color:#fed5ac; padding:4px 9px }
.caption button { font-size:21px }
.no-video { padding:42px 0; text-align:center; background:#080d1840; border-radius:14px; color:#c9cbd5 }
@media(max-width:767px) {
  .screening { grid-template-columns:minmax(0,1fr) }
  .queue { grid-column:1; grid-row:3; height:min(320px,43svh) }
  .caption { grid-row:2 }
  .screen { border-radius:12px }
}
</style>
