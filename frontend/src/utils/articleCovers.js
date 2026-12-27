const assets = import.meta.glob('../assets/covers/*.webp', { eager: true, import: 'default' })
const groups = ['city', 'seasons', 'objects', 'people', 'weather', 'animals', 'tech', 'fantasy', 'food', 'paper']
export const coverGroups = groups.map(key => ({
  key, covers: Array.from({ length: key === 'paper' ? 4 : 3 }, (_, i) => {
    const id = key + '-' + (i + 1)
    return { id, src: assets['../assets/covers/' + id + '.webp'], seed: [1, 4, 2, 7][i] }
  })
}))
export const covers = coverGroups.flatMap(group => group.covers)
export const coverById = Object.assign(Object.create(null), Object.fromEntries(covers.map(cover => [cover.id, cover])))
export function choicesFor(key) {
  return coverGroups.find(group => group.key === key)?.covers || covers
}

// Reserve fixed covers before drawing. Keep the same fallback through filtering, paging and view changes.
// Keep the chosen illustration consistent when opening a card in this session.
const recent = new Map()
export function readingCover(article) {
  const preset = article.coverPreset || 'random'
  const pool = choicesFor(preset)
  const saved = recent.get(article.id)
  return coverById[preset] || (saved?.key === preset && saved.cover) || pool[(Number(article.id) || 0) % pool.length]
}
export const projectArt = [...choicesFor('tech'), ...choicesFor('city'), ...choicesFor('objects')]

export function createCoverPicker() {
  const picks = new Map()
  return articles => {
    const selected = new Map()
    const used = new Set()
    for (const article of articles) {
      const key = article.coverPreset || 'random'
      const saved = picks.get(article.id) || recent.get(article.id)
      const cover = coverById[key] || (saved?.key === key && saved.cover)
      if (!cover) continue
      selected.set(article.id, cover)
      used.add(cover.id)
    }
    for (const article of articles) {
      if (selected.has(article.id)) continue
      const key = article.coverPreset || 'random'
      const pool = choicesFor(key)
      const available = pool.filter(item => !used.has(item.id))
      const options = available.length ? available : pool
      const cover = options[Math.floor(Math.random() * options.length)]
      selected.set(article.id, cover)
      picks.set(article.id, { key, cover })
      recent.set(article.id, { key, cover })
      if (recent.size > 300) recent.delete(recent.keys().next().value)
      used.add(cover.id)
    }
    return selected
  }
}
