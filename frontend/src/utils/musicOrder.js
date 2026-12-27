// Keep shuffle state across the music page, floating controls and MediaSession.
// A round includes the song already playing when shuffle is enabled.
export function createMusicOrder(random = Math.random) {
  const heard = new Set()
  const history = []
  function reset() {
    heard.clear()
    history.length = 0
  }
  function choose({ playlist, current, mode, direction = 1, ended = false, unavailable }) {
    const count = playlist.length
    const playable = i => !unavailable.has(playlist[i].id)
    if (!count) return -1
    if (ended && mode === 'single') return playable(current) ? current : -1
    if (mode !== 'random') {
      for (let n = 1; n <= count; n++) {
        const index = (current + direction * n + count) % count
        if (playable(index)) return index
      }
      return -1
    }
    if (direction < 0) {
      while (history.length) {
        const previous = history.pop()
        if (previous !== current && playable(previous)) return previous
      }
    }
    const others = playlist.map((_, i) => i).filter(i => i !== current && playable(i))
    if (!others.length) return playable(current) ? current : -1
    heard.add(current)
    let candidates = others.filter(i => !heard.has(i))
    if (!candidates.length) {
      heard.clear()
      heard.add(current)
      candidates = others
    }
    if (playable(current)) {
      history.push(current)
      if (history.length > count) history.shift()
    }
    return candidates[Math.floor(random() * candidates.length)]
  }
  return { choose, reset }
}
