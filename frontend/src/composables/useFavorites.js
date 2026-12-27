// 文章收藏（书签）：localStorage 存储，无需登录，模块级单例跨组件共享
import { ref, readonly } from 'vue'

const STORAGE_KEY = 'yuzhon_favorites'

const favorites = ref(load())

function load() {
  try {
    const raw = localStorage.getItem(STORAGE_KEY)
    const arr = raw ? JSON.parse(raw) : []
    return Array.isArray(arr) ? arr : []
  } catch {
    return []
  }
}

function save() {
  try {
    localStorage.setItem(STORAGE_KEY, JSON.stringify(favorites.value))
  } catch {
    // 配额满 / 隐私模式等异常：本地收藏降级为不持久化，不阻断使用
  }
}

function isFavorite(id) {
  return favorites.value.some(f => f.id === id)
}

function toggle(article) {
  const idx = favorites.value.findIndex(f => f.id === article.id)
  if (idx >= 0) {
    favorites.value.splice(idx, 1)
  } else {
    favorites.value.unshift({
      id: article.id,
      slug: article.slug || '',
      title: article.title || '',
      coverImage: article.coverImage || '',
      createdAt: article.createdAt || ''
    })
  }
  save()
}

function remove(id) {
  favorites.value = favorites.value.filter(f => f.id !== id)
  save()
}

export function useFavorites() {
  return { favorites: readonly(favorites), isFavorite, toggle, remove }
}
