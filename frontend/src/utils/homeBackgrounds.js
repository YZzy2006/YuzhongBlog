const assets = import.meta.glob('../assets/home/*.webp', { eager: true, import: 'default' })
const builtin = Object.fromEntries(Object.entries(assets).map(([file, url]) => [
  'builtin:' + file.split('/').pop().replace(/\.webp$/, ''), url
]))

// Only selected illustrations face the title on desktop. Uploads keep their orientation.
const framing = {
  '01-blossom': { mobileX: 87 },
  '02-harbor': { mirror: true, y: 57, mobileX: 19 },
  '03-willow': { y: 96, mobileX: 83, mobile: 60 },
  '04-sunset': { mirror: true, y: 40, mobileX: 14 },
  '05-smile': { mobileX: 87 },
  '06-cafe': { mirror: true, y: 55 },
  '07-lake': { y: 97, mobile: 58 },
  '08-snow': { mirror: true, x: 30, y: 45 },
  '09-cat': { x: 68, y: 70, mobile: 57 },
  // Black side bars are baked into this file. Keep the central 79% in frame.
  '10-surprise': { overscan: 127 },
  '11-study': { x: 72 },
}

export function defaultGallery() {
  const images = Object.keys(builtin).sort().map(source => {
    const name = source.slice(8)
    const { x = 50, y = 50 } = framing[name] || {}
    return { source, name, x, y, enabled: true }
  })
  return { images, seconds: 12, revision: 0 }
}

export function backgroundUrl(source) {
  return source.startsWith('builtin:') ? builtin[source] : source
}

export function backgroundStyle(image) {
  const frame = image.source.startsWith('builtin:') && framing[image.source.slice(8)] || {}
  const mobileX = image.x === (frame.x ?? 50) ? frame.mobileX ?? image.x : image.x
  return {
    '--focus': image.x + '% ' + image.y + '%',
    '--image-width': (frame.overscan ?? 100) + '%',
    '--image-direction': frame.mirror ? -1 : 1,
    '--mobile-height': (frame.mobile || 69) + '%',
    '--mobile-focus': mobileX + '% ' + image.y + '%',
  }
}
