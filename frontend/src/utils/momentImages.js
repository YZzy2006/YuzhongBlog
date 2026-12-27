// Timeline entries can carry either the API's JSON string or an already parsed list.
export function momentImages(entry) {
  if (!entry) return []
  let list = entry.images
  if (typeof list === 'string') {
    try { list = JSON.parse(list) } catch { list = [] }
  }
  const urls = [entry.coverImage, ...(Array.isArray(list) ? list : [])]
    .filter(url => typeof url === 'string' && url.trim())
    .map(url => url.trim())
  return [...new Set(urls)]
}
