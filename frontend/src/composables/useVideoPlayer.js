import { computed, onMounted, onDeactivated, ref, watch } from 'vue'
import { useMusicPlayer } from './useMusicPlayer'
import request from '../utils/request'

// The theatre owns its iframe. No global iframe selectors or shared progress events.
export function useVideoPlayer() {
  const { playlist, pause, engaged, isLoading } = useMusicPlayer()
  const curated = ref([])
  const selected = ref('')
  const loading = ref(true)
  const failed = ref(false)
  const playing = ref(false)
  const videos = computed(() => {
    if (curated.value.length) return curated.value
    const entries = new Map()
    for (const song of playlist.value) {
      if (song.source !== 'bilibili' || !song.bvid || entries.has(song.bvid)) continue
      entries.set(song.bvid, { bvid:song.bvid, title:song.name, author:song.artist,
        cover:song.coverUrl, duration:song.videoDuration })
    }
    return [...entries.values()]
  })
  const current = computed(() => videos.value.find(v => v.bvid === selected.value) || videos.value[0])
  const busy = computed(() => loading.value || (!videos.value.length && isLoading.value))
  async function refresh() {
    loading.value = true
    failed.value = false
    try {
      const data = await request.get('/api/video/list')
      curated.value = (Array.isArray(data) ? data : []).filter(v => /^BV[a-zA-Z0-9]{10}$/.test(v?.bvid))
    } catch { failed.value = true }
    finally { loading.value = false }
  }
  function open(video) {
    if (!video) return
    pause()
    selected.value = video.bvid
    playing.value = true
  }
  function stop() { playing.value = false }
  watch(engaged, active => { if (active) stop() }, { flush:'sync' })
  onDeactivated(stop)
  onMounted(refresh)
  return { current, videos, busy, failed, playing, refresh, open, stop }
}
