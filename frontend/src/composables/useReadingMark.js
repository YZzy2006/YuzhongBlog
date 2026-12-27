import { shallowRef } from 'vue'
import { onBeforeRouteLeave, onBeforeRouteUpdate } from 'vue-router'

// One in-memory bookmark for the current tab. No tracking or persistent history.
export const bookmark = shallowRef(null)

export function useReadingMark(article, title, progress, heading) {
  function save() {
    const item = article.value
    if (!item) return
    if (progress.value >= 98) {
      if (bookmark.value?.id === item.id) bookmark.value = null
    } else if (progress.value >= 3) {
      bookmark.value = { id:item.id, slug:item.slug || item.id, title:title.value,
        percent:Math.round(progress.value), heading:heading.value }
    }
  }
  onBeforeRouteLeave(save)
  onBeforeRouteUpdate(save)
}
