<template>
  <div class="music-page" :class="{ 'is-night': isNight }">
    <div class="listening-room" :class="{ immersive, spinning:isPlaying }" ref="room">
      <div class="soundscape" aria-hidden="true"></div>
      <header class="station">
        <h1>{{ $t('music.title') }}</h1>
        <span class="wave" aria-hidden="true" :class="{ playing:isPlaying }">
          <i v-for="(bar,i) in [6,12,20,9,15,25,14,8,20,10,6]" :key="i" :style="{height:bar+'px', animationDelay: -i*.34+'s'}"></i>
        </span>
        <p>{{ $t('music.desc') }}</p>
        <button v-if="currentSong" type="button" class="listen-mode" :aria-pressed="immersive" @click="immersive=!immersive">
          <svg viewBox="0 0 24 24" width="18" height="18" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true">
            <path :d="immersive ? 'M8 3v5H3m13-5v5h5M3 16h5v5m8 0v-5h5' : 'M3 9V4h5m8 0h5v5M3 15v5h5m13-5v5h-5'"/>
          </svg>
          {{ locale.startsWith('en') ? (immersive?'Exit':'Immerse') : (immersive?'退出沉浸':'沉浸听歌') }}
        </button>
      </header>
    <!-- Loading -->
    <div v-if="isLoading" class="music-loading">
      <div class="music-loading-disc">♪</div>
      <span class="music-loading-text">{{ $t('music.connecting') }}</span>
    </div>

    <!-- No songs -->
    <div v-else-if="playlist.length === 0" class="music-empty">
      <ListeningDeck />
      <span role="status">{{ $t(playlistFailed ? 'music.serviceUnavailable' : 'music.noSongs') }}</span>
      <button class="retry-music" @click="fetchPlaylist">{{ $t('common.retry') }}</button>
    </div>

    <!-- Main content -->
    <div v-else class="music-content">


      <div class="music-grid">
        <!-- Left: Disc console -->
        <div class="music-disc-panel">
          <div class="disc-info-wrapper">
            <ListeningDeck :cover="currentSong?.coverUrl" :playing="isPlaying" />
            <div class="song-info">
              <h2 class="song-name">{{ currentSong?.name || '' }}</h2>
              <p class="song-artist">{{ currentSong?.artist || '' }}</p>
            </div>
          </div>

          <div class="transport-wrapper">
            <MusicClock v-slot="{ percent, time, seekEvents, seekStyle }">
              <div class="seek-bar">
                <input
                  type="range"
                  min="0"
                  max="100"
                  :value="percent"
                  step=".1" :aria-label="$t('home.progress')" :disabled="!duration" :aria-valuetext="formatTime(time)" v-on="seekEvents"
                  class="seek-input"
                  :style="seekStyle"
                />
                <div class="seek-time">
                  <span>{{ estimated ? '≈ ' : '' }}{{ formatTime(time) }}</span>
                  <span role="status" v-if="problem">{{ problem }}</span>
                  <span v-else-if="pending" role="status">{{ $t('music.buffering') }}</span>
                  <span v-else-if="estimated">{{ $t('music.approximate') }}</span>
                  <span>{{ formatTime(duration) }}</span>
                </div>
              </div>
            </MusicClock>
              <button v-if="currentSong?.source === 'bilibili' && engaged" class="native-toggle" @click="showNative()">{{ $t('music.native') }}</button>
              <a
                v-if="currentSong?.source === 'bilibili' && currentSong?.bvid"
                :href="`https://www.bilibili.com/video/${currentSong.bvid}`"
                target="_blank"
                rel="noopener"
                class="bilibili-link"
              >{{ $t('music.watchOnBilibili') }} ↗</a>

              <a v-if="currentSong?.source === 'netease'" :href="'https://music.163.com/song?id=' + currentSong.id"
                class="bilibili-link" target="_blank" rel="noopener noreferrer">{{ $t('music.openNetease') }} ↗</a>

          <!-- Controls -->
          <div class="transport">
            <button class="ctrl-btn mode-btn" @click="cyclePlayMode" :title="playModeLabel" :aria-label="playModeLabel">
              <svg v-if="playMode === 'loop'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/></svg>
              <svg v-else-if="playMode === 'single'" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="17 1 21 5 17 9"/><path d="M3 11V9a4 4 0 0 1 4-4h14"/><polyline points="7 23 3 19 7 15"/><path d="M21 13v2a4 4 0 0 1-4 4H3"/><text x="10" y="15" font-size="8" fill="currentColor" stroke="none" font-weight="bold">1</text></svg>
              <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polyline points="16 3 21 3 21 8"/><line x1="4" y1="20" x2="21" y2="3"/><polyline points="21 16 21 21 16 21"/><line x1="15" y1="15" x2="21" y2="21"/><line x1="4" y1="4" x2="9" y2="9"/></svg>
            </button>
            <button class="ctrl-btn" :aria-label="$t('home.prevTrack')" @click="prev">
              <svg viewBox="0 0 24 24" fill="currentColor"><path d="M6 6h2v12H6zm3.5 6l8.5 6V6z"/></svg>
            </button>
            <button class="ctrl-btn play-btn" :aria-label="$t(engaged ? 'home.pauseTrack' : 'home.playTrack')" @click="togglePlay">
              <svg v-if="!engaged" viewBox="0 0 24 24" fill="currentColor"><path d="M8 5v14l11-7z"/></svg>
              <svg v-else viewBox="0 0 24 24" fill="currentColor"><path d="M6 19h4V5H6v14zm8-14v14h4V5h-4z"/></svg>
            </button>
            <button class="ctrl-btn" :aria-label="$t('home.nextTrack')" @click="next">
              <svg viewBox="0 0 24 24" fill="currentColor"><path d="M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z"/></svg>
            </button>
            <div class="volume-area" @mouseenter="onVolumeAreaMouseEnter" @mouseleave="onVolumeAreaMouseLeave">
              <Transition name="vol">
                <div v-if="showVolume" class="volume-slider">
                  <input
                    type="range" min="0" max="1" step="0.01"
                    :value="isMuted ? 0 : volume"
                    @input="onVolumeInput"
                    class="volume-input" :aria-label="$t('gallery.volume')"
                    :style="volumeStyle"
                  />
                </div>
              </Transition>
              <button class="ctrl-btn volume-btn" :aria-label="$t('gallery.volume')" :class="{ active: showVolume }" @click="onVolumeBtnClick">
                <svg v-if="isMuted || volume === 0" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><line x1="23" y1="9" x2="17" y2="15"/><line x1="17" y1="9" x2="23" y2="15"/></svg>
                <svg v-else viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"/><path d="M19.07 4.93a10 10 0 0 1 0 14.14M15.54 8.46a5 5 0 0 1 0 7.07"/></svg>
              </button>
              <Transition name="tip">
                <div v-if="showBilibiliVolTip" class="bilibili-vol-tip">{{ t('music.bilibiliVolumeTip') }}</div>
              </Transition>
            </div>
          </div>
          </div>
        </div>

        <!-- Right: Lyrics / Playlist / Video -->
        <div v-if="immersive" class="solo">
          <div class="ribbons" aria-hidden="true">
            <i v-for="n in 31" :key="n" :style="{ '--bar': (10+Math.abs(Math.sin(n*3.78))*54*Math.sin(n*Math.PI/32))+'px', '--delay': -n*.17+'s' }"></i>
          </div>
          <div :key="currentSong?.id" class="solo-title">{{ currentSong?.name }}</div>
          <div class="solo-artist">{{ currentSong?.artist }}</div>
          <p :key="activeLyricIndex">{{ lyrics[activeLyricIndex]?.text || '♫' }}</p>
        </div>
        <div v-show="!immersive" class="music-right-panel">
          <div class="tab-bar-wrapper">
            <div class="tab-bar">
              <button
                class="tab-btn"
                :class="{ active: activeTab === 'lyrics' }"
                @click="activeTab = 'lyrics'"
              >{{ $t('music.lyrics') }}</button>
              <button
                class="tab-btn"
                :class="{ active: activeTab === 'playlist' }"
                @click="activeTab = 'playlist'"
              >{{ $t('music.playlist') }}</button>
              <button class="tab-btn" @click="goToVideo">{{ $t('music.video') }}</button>
            </div>
          </div>

          <!-- Lyrics Tab -->
          <div v-if="activeTab === 'lyrics'" class="lyrics-panel tab-fade-in">
            <div class="lyrics-fade-top"></div>
            <div class="lyrics-fade-bottom"></div>
            <div ref="lyricContainer" class="lyrics-scroll" @keydown.stop>
              <div class="lyrics-padding">
                <div
                  v-for="(line, i) in lyrics"
                  :key="i"
                  :ref="el => { if (i === activeLyricIndex) activeLyricEl = el }"
                  class="lyric-line" role="button" tabindex="0" @keydown.enter="onLyricClick(line)" @keydown.space.prevent="onLyricClick(line)"
                  :class="{ active: i === activeLyricIndex }"
                  @click="onLyricClick(line)"
                >
                  <p>{{ line.text }}</p>
                </div>
                <div v-if="lyrics.length === 0" class="lyrics-empty">
                  <div class="lyrics-empty-icon">♫</div>
                  <p>{{ $t('music.noLyrics') || '暂无歌词' }}</p>
                </div>
              </div>
            </div>
          </div>

          <!-- Playlist Tab -->
          <div v-if="activeTab === 'playlist'" class="playlist-panel tab-fade-in">
            <div class="playlist-search">
              <svg class="search-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="11" cy="11" r="8"/><line x1="21" y1="21" x2="16.65" y2="16.65"/></svg>
              <input
                v-model="searchQuery"
                :placeholder="$t('music.searchPlaceholder')"
                class="search-input"
              />
              <button v-if="searchQuery" class="search-clear" @click="searchQuery = ''">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><line x1="18" y1="6" x2="6" y2="18"/><line x1="6" y1="6" x2="18" y2="18"/></svg>
              </button>
            </div>
            <div class="playlist-list" :aria-label="$t('music.playlist')">
              <TransitionGroup name="playlist-item">
                <div
                  v-for="song in filteredPlaylist"
                  :key="song.id"
                  class="playlist-item" role="button" tabindex="0" @keydown.enter="playSong(playlist.indexOf(song))" @keydown.space.prevent="playSong(playlist.indexOf(song))"
                  :class="{ active: song.id === currentSong?.id }"
                  @click="playSong(playlist.indexOf(song))"
                >
                  <div class="playlist-cover">
                    <img v-if="song.coverUrl && !failedCovers.has(song.coverUrl)" :src="song.coverUrl" @error="failedCovers.add(song.coverUrl)" alt="cover" loading="lazy" />
                    <div v-else class="playlist-cover-placeholder">♪</div>
                    <!-- Playing indicator -->
                    <div v-if="song.id === currentSong?.id && isPlaying" class="playlist-playing">
                      <span></span><span></span><span></span>
                    </div>
                  </div>
                  <div class="playlist-info">
                    <span class="playlist-song-name">{{ song.name }}</span>
                    <span class="playlist-song-artist"><span v-if="unavailable.has(song.id)" class="failed-source">{{ $t('music.retryTrack') }} · </span>{{ song.artist }}</span>
                  </div>
                </div>
              </TransitionGroup>
            </div>
          </div>
        </div>
      </div>

    </div>
    </div>
    <VideoTheatre />
  </div>
</template>

<script setup>
import ListeningDeck from '../components/ListeningDeck.vue'
import { inject, ref, computed, watch, nextTick, onMounted, onUnmounted } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import { useMusicPlayer } from '../composables/useMusicPlayer'
import VideoTheatre from '../components/VideoTheatre.vue'
import MusicClock from '../components/MusicClock.vue'

const { t, locale } = useI18n()
const immersive = ref(false)
const room = ref(null)
let visibility
function exitSolo(event) {
  if (event.key === 'Escape') immersive.value = false
}
onMounted(() => {
  window.addEventListener('keydown', exitSolo)
  if (!window.IntersectionObserver) return
  visibility = new IntersectionObserver(([entry]) => {
    entry.target.classList.toggle('out-of-view', !entry.isIntersecting)
  })
  visibility.observe(room.value)
})
onUnmounted(() => {
  window.removeEventListener('keydown', exitSolo)
  visibility?.disconnect()
})

const {
  playlist, currentSong, isPlaying, engaged, pending, problem, unavailable, estimated, showNative, duration,
  lyrics, activeLyricIndex, isLoading, volume, isMuted, playMode,
  initialize, fetchPlaylist, playlistFailed, togglePlay, next, prev, seek, setVolume, toggleMute,
  cyclePlayMode, playSong, formatTime
} = useMusicPlayer()

function goToVideo() {
  document.getElementById('video-theatre')?.scrollIntoView({ behavior:matchMedia('(prefers-reduced-motion:reduce)').matches ? 'instant' : 'smooth' })
}
const activeTab = ref('lyrics')
const searchQuery = ref('')
const route = useRoute()
watch(() => route.query.track, (track, previous) => {
  if (route.name !== 'Music') return
  if (typeof track === 'string') {
    immersive.value = false
    activeTab.value = 'playlist'
    searchQuery.value = track
  } else if (previous) searchQuery.value = ''
}, { immediate: true })
const showVolume = ref(false)
const showBilibiliVolTip = ref(false)
const isTouchDevice = ref(false)
let bilibiliVolTipTimer = null
const lyricContainer = ref(null)
let activeLyricEl = null
const isNight = inject('journalNight', ref(false))
watch(immersive, async value => {
  if (value || activeTab.value !== 'lyrics') return
  await nextTick()
  if (activeLyricEl && lyricContainer.value) {
    const list = lyricContainer.value
    list.scrollTop = activeLyricEl.offsetTop - (list.clientHeight - activeLyricEl.offsetHeight) / 2
  }
})
const failedCovers = ref(new Set())
// Warm the connections on this page without downloading any track.
const connections = []
function connect(origin) {
  if (navigator.connection?.saveData || document.head.querySelector('link[rel="preconnect"][href="'+origin+'"]')) return
  const hint = document.createElement('link')
  hint.rel = 'preconnect'
  hint.href = origin
  connections.push(hint)
  document.head.appendChild(hint)
}

const volumeStyle = computed(() => ({
  background: `linear-gradient(to right, #3b82f6 ${(isMuted.value ? 0 : volume.value) * 100}%, rgba(0,0,0,0.15) 0)`
}))

const playModeLabel = computed(() => {
  const modes = { loop: 'music.playModeLoop', single: 'music.playModeSingle', random: 'music.playModeRandom' }
  return t(modes[playMode.value] || '')
})

const filteredPlaylist = computed(() => {
  if (!searchQuery.value.trim()) return playlist.value
  const q = searchQuery.value.toLowerCase()
  return playlist.value.filter(s =>
    (s.name || '').toLowerCase().includes(q) ||
    (s.artist || '').toLowerCase().includes(q)
  )
})

function onVolumeInput(e) {
  if (currentSong.value?.source === 'bilibili') {
    flashBilibiliVolTip()
    return
  }
  setVolume(Number(e.target.value))
}

function flashBilibiliVolTip() {
  showBilibiliVolTip.value = true
  clearTimeout(bilibiliVolTipTimer)
  bilibiliVolTipTimer = setTimeout(() => { showBilibiliVolTip.value = false }, 2000)
}

function onToggleMute() {
  if (currentSong.value?.source === 'bilibili') {
    flashBilibiliVolTip()
    return
  }
  toggleMute()
}

function onVolumeBtnClick(e) {
  if (isTouchDevice.value) {
    e.stopPropagation()
    showVolume.value = !showVolume.value
  } else {
    onToggleMute()
  }
}

function onVolumeAreaMouseEnter() {
  if (!isTouchDevice.value) showVolume.value = true
}

function onVolumeAreaMouseLeave() {
  if (!isTouchDevice.value) showVolume.value = false
}

function onDocumentClick() {
  if (isTouchDevice.value && showVolume.value) {
    showVolume.value = false
  }
}

function onLyricClick(line) {
  if (duration.value > 0) {
    seek(Math.min(100, (line.time / duration.value) * 100))
  }
}

// Auto-scroll lyrics
watch([activeLyricIndex, activeTab, lyrics, () => route.name], async () => {
  if (route.name !== 'Music' || activeTab.value !== 'lyrics') return
  await nextTick()
  if (activeLyricEl && lyricContainer.value) {
    const container = lyricContainer.value
    const el = activeLyricEl
    const top = el.offsetTop - container.offsetHeight / 2 + el.offsetHeight / 2
    container.scrollTo({ top, behavior: matchMedia('(prefers-reduced-motion:reduce)').matches ? 'instant' : 'smooth' })
  }
})

onMounted(() => {
  initialize()
  connect('https://music.163.com')
  connect('https://player.bilibili.com')
  isTouchDevice.value = 'ontouchstart' in window || navigator.maxTouchPoints > 0
  document.addEventListener('click', onDocumentClick)
})

onUnmounted(() => {
  document.removeEventListener('click', onDocumentClick)
  clearTimeout(bilibiliVolTipTimer)
  connections.forEach(hint => hint.remove())
})
</script>

<style scoped>
.failed-source { color:#ffbe83 }
.native-toggle { display:block; margin:0 auto 5px; padding:4px 12px; background:#ffffff12; color:#ffdaac; border:1px solid #ffdaac44; border-radius:18px; cursor:pointer }
.native-toggle:hover { background:#ffffff24 }
/* ========== Page Root ========== */
.music-page {
  min-height: 60vh;
  position: relative;
  padding: 0 0 40px;
  display: flex;
  flex-direction: column;
}

.music-loading, .music-empty {
  position: relative;
  z-index: 1;
  min-height: 60vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
}

.music-loading-disc {
  width: 64px;
  height: 64px;
  border-radius: 50%;
  background: linear-gradient(135deg, #3b82f6, #60a5fa);
  color: white;
  font-size: 28px;
  display: flex;
  align-items: center;
  justify-content: center;
  animation: spin 2s linear infinite;
}

.music-loading-text, .music-empty span {
  font-size: 14px;
  color: #64748b;
  font-weight: 900;
  letter-spacing: 0.1em;
}

.music-empty { min-height:clamp(300px,46svh,520px); border-radius:24px; border:1px solid var(--line); background:radial-gradient(ellipse at 50% 35%,#a599de29,transparent 70%),var(--surface) }
.music-empty span { color:var(--muted) }
.retry-music { border-radius:22px; cursor:pointer; padding:9px 24px; color:var(--tint); border:1px solid var(--line); background:var(--surface) }
.retry-music:hover { border-color:currentColor }


@keyframes spin { to { transform: rotate(360deg); } }

/* ========== Content Container ========== */
.music-content {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 80rem; /* max-w-7xl */
  margin: 0 auto;
  padding: 0 16px;
}

/* ========== Header ========== */
.music-header {
  text-align: center;
  margin-bottom: 24px;
}

.music-title {
  font-size: 30px;
  font-weight: 900;
  color: #1e293b;
  letter-spacing: 0.1em;
  margin-bottom: 4px;
  transition: color 0.7s ease;
}

.music-desc {
  font-size: 12px;
  color: #475569;
  font-weight: 500;
  letter-spacing: 0.05em;
  transition: color 0.7s ease;
}

.is-night .music-title { color: #e2e8f0; }
.is-night .music-desc { color: #64748b; }

/* ========== Grid ========== */
.music-grid {
  display: flex;
  flex-direction: column;
  gap: 24px;
  width: 100%;
}

/* ========== Disc Panel (Left) ========== */
.music-disc-panel {
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 32px;
  padding: 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
  min-height: 460px;
  position: relative;
  overflow: hidden;
  transition: all 0.5s ease;
  flex-shrink: 0;
}

.is-night .music-disc-panel {
  background: rgba(30, 41, 59, 0.5);
  border-color: rgba(255, 255, 255, 0.1);
}

/* ========== Disc Info Wrapper ========== */
.disc-info-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 0;
  width: 100%;
}

/* ========== Transport Wrapper ========== */
.transport-wrapper {
  width: 100%;
  margin-top: auto;
  flex-shrink: 0;
}

/* ========== Song Info ========== */
.song-info {
  text-align: center;
  margin-bottom: 8px;
  width: 100%;
  padding: 0 8px;
}

.song-name {
  font-size: 18px;
  font-weight: 900;
  color: #1e293b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  letter-spacing: -0.025em;
  filter: drop-shadow(0 1px 1px rgb(0 0 0 / 0.05));
  transition: color 0.7s ease;
}

.song-artist {
  font-size: 12px;
  color: #64748b;
  margin-top: 4px;
  font-weight: 700;
  letter-spacing: 0.1em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.7s ease;
}

.is-night .song-name { color: #e2e8f0; }
.is-night .song-artist { color: #64748b; }

/* ========== Seek Bar ========== */
.seek-bar {
  width: 100%;
  margin-bottom: 24px;
  padding: 0 4px;
}

.seek-input, .volume-input {
  -webkit-appearance: none;
  appearance: none;
  width: 100%;
  height: 4px;
  border-radius: 999px;
  outline: none;
  cursor: pointer;
}

.seek-input::-webkit-slider-thumb,
.volume-input::-webkit-slider-thumb {
  -webkit-appearance: none;
  width: 12px;
  height: 12px;
  border-radius: 50%;
  background: #3b82f6;
  cursor: pointer;
}

.seek-time {
  display: flex;
  justify-content: space-between;
  font-size: 10px;
  font-weight: 700;
  color: #64748b;
  margin-top: 6px;
  font-variant-numeric: tabular-nums;
}

.is-night .seek-time { color: #64748b; }

.bilibili-loading {
  color: #3b82f6;
  animation: bilibiliPulse 1s ease-in-out infinite;
}

@keyframes bilibiliPulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.4; }
}

/* Bilibili link */
.bilibili-link {
  font-size: 11px;
  color: #3b82f6;
  text-decoration: none;
  font-weight: 700;
  transition: color 0.2s;
}

.bilibili-link:hover {
  color: #2563eb;
  text-decoration: underline;
}

/* ========== Transport Controls ========== */
.transport {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  margin-top: auto;
  padding: 0 4px;
}

.ctrl-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  border: none;
  background: none;
  cursor: pointer;
  color: #334155;
  transition: transform 0.15s ease;
  padding: 8px;
}

.ctrl-btn:hover {
  color: #3b82f6;
  transform: scale(1.1);
}

.is-night .ctrl-btn { color: #cbd5e1; }
.is-night .ctrl-btn:hover { color: #60a5fa; }

.ctrl-btn svg {
  width: 24px;
  height: 24px;
}

.play-btn {
  width: 56px;
  height: 56px;
  background: #3b82f6;
  border-radius: 50%;
  color: white;
  box-shadow: 0 20px 25px -5px rgba(59, 130, 246, 0.4);
  transition: transform 0.15s ease;
  padding: 0;
}

.play-btn:hover {
  background: #3b82f6;
  color: white;
  transform: scale(1.05);
}

.play-btn svg {
  width: 28px;
  height: 28px;
  margin-left: 2px;
}

.mode-btn svg {
  width: 18px;
  height: 18px;
}

/* ========== Volume ========== */
.volume-area {
  position: relative;
  display: flex;
  align-items: center;
}

.volume-slider {
  display: flex;
  overflow: hidden;
  align-items: center;
  margin-right: 8px;
  background: rgba(255, 255, 255, 0.3);
  backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.2);
  border-radius: 999px;
  padding: 6px 12px;
  width: 80px;
}

.is-night .volume-slider {
  background: rgba(0, 0, 0, 0.2);
  border-color: rgba(255, 255, 255, 0.08);
}

.volume-btn {
  border-radius: 50%;
}

.volume-btn.active {
  background: #3b82f6;
  color: white;
  box-shadow: 0 10px 15px -3px rgba(59, 130, 246, 0.4);
}

.vol-enter-active, .vol-leave-active {
  transition: width 0.2s ease, opacity 0.2s ease;
}
.vol-enter-from, .vol-leave-to {
  width: 0;
  opacity: 0;
}

.bilibili-vol-tip {
  position: absolute;
  bottom: calc(100% + 8px);
  right: 0;
  white-space: nowrap;
  font-size: 12px;
  padding: 6px 12px;
  background: rgba(30, 41, 59, 0.9);
  color: #e2e8f0;
  border-radius: 8px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.2);
  pointer-events: none;
  z-index: 10;
}

.bilibili-vol-tip::after {
  content: '';
  position: absolute;
  top: 100%;
  right: 12px;
  border: 5px solid transparent;
  border-top-color: rgba(30, 41, 59, 0.9);
}

.tip-enter-active, .tip-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.tip-enter-from, .tip-leave-to {
  opacity: 0;
  transform: translateY(4px);
}

/* ========== Right Panel ========== */
.music-right-panel {
  background: rgba(255, 255, 255, 0.4);
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
  border: 1px solid rgba(255, 255, 255, 0.4);
  border-radius: 32px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
  display: flex;
  flex-direction: column;
  overflow: hidden;
  height: 450px;
  position: relative;
  transition: color 0.7s ease;
  flex-shrink: 0;
}

.is-night .music-right-panel {
  background: rgba(30, 41, 59, 0.5);
  border-color: rgba(255, 255, 255, 0.1);
}

/* ========== Tab Bar ========== */
.tab-bar-wrapper {
  display: flex;
  justify-content: center;
  padding: 16px 16px 0;
  flex-shrink: 0;
}

.tab-bar {
  display: flex;
  gap: 4px;
  padding: 4px;
  background: rgba(255, 255, 255, 0.5);
  border-radius: 999px;
  box-shadow: inset 0 2px 4px 0 rgb(0 0 0 / 0.05);
  border: 1px solid rgba(255, 255, 255, 0.4);
  width: 192px;
}

.is-night .tab-bar {
  background: rgba(15, 23, 42, 0.5);
  border-color: rgba(255, 255, 255, 0.1);
}

.tab-btn {
  flex: 1;
  padding: 6px 0;
  border: none;
  background: none;
  border-radius: 999px;
  font-size: 12px;
  font-weight: 900;
  color: #64748b;
  cursor: pointer;
  transition: all 0.2s ease;
}

.tab-btn.active {
  background: #3b82f6;
  color: white;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
}

.tab-btn:hover:not(.active) {
  color: #3b82f6;
}

/* ========== Lyrics Panel ========== */
.lyrics-panel {
  flex: 1;
  position: relative;
  overflow: hidden;
}

.lyrics-fade-top, .lyrics-fade-bottom {
  position: absolute;
  left: 0;
  right: 0;
  height: 128px;
  pointer-events: none;
  z-index: 10;
}

.lyrics-fade-top {
  top: 0;
  background: linear-gradient(to bottom, rgba(255,255,255,0.4), transparent);
}

.lyrics-fade-bottom {
  bottom: 0;
  background: linear-gradient(to top, rgba(255,255,255,0.4), transparent);
}

.is-night .lyrics-fade-top { background: linear-gradient(to bottom, rgba(30,41,59,0.6), transparent); }
.is-night .lyrics-fade-bottom { background: linear-gradient(to top, rgba(30,41,59,0.6), transparent); }

.lyrics-scroll {
  height: 100%;
  overflow-y: auto;
  scroll-behavior: smooth;
  position: relative;
  padding: 0 16px;
  -webkit-mask-image: linear-gradient(to bottom, transparent 0%, black 15%, black 85%, transparent 100%);
  mask-image: linear-gradient(to bottom, transparent 0%, black 15%, black 85%, transparent 100%);
}

.lyrics-scroll::-webkit-scrollbar { display: none; }
.lyrics-scroll { -ms-overflow-style: none; scrollbar-width: none; }

.lyrics-padding {
  padding: 30vh 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
  text-align: center;
}

.lyric-line {
  padding: 6px 8px;
  border-radius: 16px;
  cursor: pointer;
  transition: all 0.7s ease;
  opacity: 0.2;
}

.lyric-line:hover { opacity: 0.4; }

.lyric-line.active {
  opacity: 1;
  transform: scale(1.05);
  padding: 8px 16px;
  background: rgba(255, 255, 255, 0.1);
}

.lyric-line p {
  font-size: 14px;
  font-weight: 900;
  color: #334155;
  transition: all 0.7s ease;
  line-height: 1.625;
  letter-spacing: -0.025em;
}

.lyric-line.active p {
  font-size: 18px;
  color: #2563eb;
  text-shadow: 0 0 20px rgba(59, 130, 246, 0.15);
}

.is-night .lyric-line p { color: #cbd5e1; }
.is-night .lyric-line.active p { color: #60a5fa; }

.lyrics-empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100%;
  gap: 12px;
}

.lyrics-empty-icon {
  font-size: 32px;
  opacity: 0.4;
  color: #3b82f6;
  animation: spin 3s linear infinite;
}

.lyrics-empty p {
  font-size: 16px;
  color: #3b82f6;
  font-weight: 900;
  animation: pulse 2s ease-in-out infinite;
}

@keyframes pulse {
  0%, 100% { opacity: 1; }
  50% { opacity: 0.5; }
}

/* ========== Playlist Panel ========== */
.playlist-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 8px 16px 16px;
  position: relative;
}

.playlist-search {
  position: relative;
  margin-bottom: 16px;
  flex-shrink: 0;
  max-width: 448px;
  width: 100%;
  margin-left: auto;
  margin-right: auto;
}

.playlist-search::before {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(59, 130, 246, 0.05);
  border-radius: 999px;
  filter: blur(20px);
  opacity: 0;
  transition: all 0.3s ease;
}

.playlist-search:focus-within::before {
  opacity: 1;
  background: rgba(59, 130, 246, 0.1);
}

.search-icon {
  position: absolute;
  left: 16px;
  top: 50%;
  transform: translateY(-50%);
  width: 16px;
  height: 16px;
  color: #94a3b8;
  pointer-events: none;
  transition: color 0.2s ease;
  z-index: 1;
}

.playlist-search:focus-within .search-icon { color: #3b82f6; }

.search-input {
  width: 100%;
  height: 40px;
  padding: 0 40px 0 44px;
  border: 1px solid rgba(255, 255, 255, 0.5);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.3);
  backdrop-filter: blur(12px);
  font-size: 12px;
  font-weight: 500;
  outline: none;
  transition: all 0.2s ease;
  position: relative;
  z-index: 1;
}

.search-input:focus {
  border-color: rgba(59, 130, 246, 0.4);
  box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.2);
}

.is-night .search-input {
  background: rgba(15, 23, 42, 0.6);
  border-color: rgba(255, 255, 255, 0.08);
  color: #e2e8f0;
}

.search-clear {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  width: 28px;
  height: 28px;
  border: none;
  background: none;
  cursor: pointer;
  color: #64748b;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  z-index: 1;
  transition: background 0.15s ease;
}

.search-clear:hover { background: rgba(0, 0, 0, 0.1); }
.search-clear svg { width: 14px; height: 14px; }

.playlist-list {
  flex: 1;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding-right: 8px;
}

.playlist-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 16px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.2s ease;
  border: 1px solid transparent;
}

.playlist-item:hover {
  background: rgba(255, 255, 255, 0.3);
}

.is-night .playlist-item:hover {
  background: rgba(30, 41, 59, 0.4);
}

.playlist-item.active {
  background: rgba(255, 255, 255, 0.6);
  border-color: rgba(59, 130, 246, 0.3);
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -2px rgba(0, 0, 0, 0.1);
}

.is-night .playlist-item.active {
  background: rgba(30, 41, 59, 0.8);
}

.playlist-cover {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  overflow: hidden;
  position: relative;
  flex-shrink: 0;
  box-shadow: 0 1px 2px 0 rgb(0 0 0 / 0.05);
}

.playlist-cover img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.playlist-cover-placeholder {
  width: 100%;
  height: 100%;
  background: linear-gradient(135deg, #3b82f6, #60a5fa);
  display: flex;
  align-items: center;
  justify-content: center;
  color: white;
  font-size: 16px;
}

.playlist-playing {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  backdrop-filter: blur(1px);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 3px;
}

.playlist-playing span {
  width: 2px;
  background: white;
  border-radius: 999px;
  animation: barBounce 1s ease-in-out infinite;
}

.playlist-playing span:nth-child(1) { height: 8px; animation-delay: 0ms; }
.playlist-playing span:nth-child(2) { height: 12px; animation-delay: 200ms; }
.playlist-playing span:nth-child(3) { height: 6px; animation-delay: 400ms; }

@keyframes barBounce {
  0%, 100% { transform: scaleY(0.4); }
  50% { transform: scaleY(1); }
}

.playlist-info {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  min-width: 0;
  flex: 1;
}

.playlist-song-name {
  font-size: 13px;
  font-weight: 900;
  color: #1e293b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s ease;
}

.playlist-item.active .playlist-song-name { color: #2563eb; }

.playlist-song-artist {
  font-size: 10px;
  font-weight: 500;
  color: #64748b;
  margin-top: 2px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.is-night .playlist-song-name { color: #e2e8f0; }
.is-night .playlist-item.active .playlist-song-name { color: #60a5fa; }
.is-night .playlist-song-artist { color: #64748b; }

/* Playlist transition */
.playlist-item-enter-active { transition: all 0.3s ease; }
.playlist-item-leave-active { transition: all 0.2s ease; }
.playlist-item-enter-from { opacity: 0; transform: translateY(8px); }
.playlist-item-leave-to { opacity: 0; transform: scale(0.95); }

/* ========== Entrance Animation ========== */
@keyframes fade-in-up {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.music-header {
  animation: fade-in-up 0.8s ease-out both;
}

/* ========== Tab Cross-fade ========== */
.tab-fade-in {
  animation: tab-fade-in 0.3s ease both;
}

@keyframes tab-fade-in {
  from { opacity: 0; }
  to { opacity: 1; }
}

/* ========== Responsive: sm (640px) ========== */
@media (min-width: 640px) {
  .music-content { padding: 0 24px; }


  .music-disc-panel {
    min-height: 500px;
  }
}

/* ========== Responsive: md (768px) ========== */
@media (min-width: 768px) {
  .music-page { padding: 0 0 40px; }

  .music-content { padding: 0 40px; }

  .music-header { text-align: left; margin-bottom: 40px; }
  .music-title { font-size: 48px; margin-bottom: 8px; }
  .music-desc { font-size: 16px; }

  .music-grid {
    display: grid;
    grid-template-columns: repeat(12, 1fr);
    gap: 32px;
    align-items: stretch;
    height: calc(100vh - 320px);
    min-height: 600px;
    max-height: 720px;
  }

  .music-disc-panel {
    grid-column: span 5 / span 5;
    min-height: 0;
    padding: 40px;
  }

  .music-right-panel {
    grid-column: span 7 / span 7;
    height: auto;
    min-height: 0;
  }




  .song-info { padding: 0 16px; margin-bottom: 24px; }
  .song-name { font-size: 20px; }
  .song-artist { font-size: 14px; margin-top: 8px; }

  .seek-bar { margin-bottom: 32px; padding: 0 12px; }
  .seek-input, .volume-input { height: 6px; }
  .seek-time { font-size: 12px; }

  .transport { padding: 0 8px; }
  .ctrl-btn svg { width: 28px; height: 28px; }
  .mode-btn svg { width: 20px; height: 20px; }

  .play-btn {
    width: 64px;
    height: 64px;
  }

  .play-btn svg { width: 32px; height: 32px; }

  .tab-bar-wrapper { padding: 24px 24px 0; }
  .tab-bar { width: 256px; }
  .tab-btn { font-size: 13px; padding: 8px 0; }

  .lyrics-fade-top, .lyrics-fade-bottom { height: 160px; }
  .lyrics-scroll { padding: 0 24px; }
  .lyrics-padding { padding: 35vh 0; gap: 24px; }
  .lyric-line { padding: 6px 16px; }
  .lyric-line.active { padding: 12px 16px; }
  .lyric-line p { font-size: 16px; }
  .lyric-line.active p { font-size: 24px; }

  .playlist-panel { padding: 16px 32px 32px; }
  .playlist-search { margin-bottom: 32px; }
  .search-input { height: 48px; font-size: 14px; }
  .playlist-list { gap: 10px; }
  .playlist-item { padding: 16px; border-radius: 16px; }
  .playlist-cover { width: 48px; height: 48px; border-radius: 12px; }
  .playlist-song-name { font-size: 15px; }
  .playlist-song-artist { font-size: 11px; }

}

/* ========== Responsive: lg (1024px) ========== */
@media (min-width: 1024px) {

  .play-btn {
    width: 80px;
    height: 80px;
  }

  .play-btn svg { width: 32px; height: 32px; }

  .song-name { font-size: 24px; }

  .transport { padding: 0 16px; }

  .lyrics-scroll { padding: 0 40px; }
}

/* ========== Scrollbar ========== */
.playlist-list::-webkit-scrollbar {
  width: 4px;
}

.playlist-list::-webkit-scrollbar-track {
  background: transparent;
}

.playlist-list::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.1);
  border-radius: 4px;
}

.is-night .playlist-list::-webkit-scrollbar-thumb {
  background: rgba(255, 255, 255, 0.1);
}
</style>
<style scoped src="../styles/listening-room.css"></style>
