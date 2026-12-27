import { paintFireflies } from '../utils/fireflies'
import { onMounted, onActivated, onBeforeUnmount, onDeactivated, ref } from 'vue'
import { gsap } from 'gsap'
import { ScrollTrigger } from 'gsap/ScrollTrigger'

gsap.registerPlugin(ScrollTrigger)

export function useGalleryMotion() {
  const stage = ref(null)
  const picture = ref(null)
  const mosaic = ref(null)
  const dust = ref(null)
  const desktop = matchMedia('(min-width: 769px) and (prefers-reduced-motion: no-preference)')
  const reduce = matchMedia('(prefers-reduced-motion: reduce)')
  let context, timeline, stopParticles
  let mounted = false
  let opened = false
  let x = 0, y = 0

  // Sample the rendered crop rather than allocating 36 full-size copies of the photo.
  function slice(img) {
    const w = mosaic.value.clientWidth
    const h = mosaic.value.clientHeight
    const style = getComputedStyle(img)
    const [fx, fy] = style.objectPosition.split(' ').map(n => parseFloat(n) / 100)
    const iw = img.clientWidth
    const scale = Math.max(iw / img.naturalWidth, h / img.naturalHeight)
    const dw = img.naturalWidth * scale
    const dh = img.naturalHeight * scale
    const left = (w - iw) / 2
    const mirror = Number(style.getPropertyValue('--image-direction')) === -1
    const ratio = Math.min(devicePixelRatio, 1.5)
    const pieces = [...mosaic.value.children]
    pieces.forEach((tile, i) => {
      const canvas = tile.firstElementChild
      const tx = i % 6 * w / 6
      const ty = Math.floor(i / 6) * h / 6
      canvas.width = Math.ceil(w / 6 * ratio)
      canvas.height = Math.ceil(h / 6 * ratio)
      const ctx = canvas.getContext('2d')
      ctx.scale(canvas.width * 6 / w, canvas.height * 6 / h)
      ctx.translate(-tx, -ty)
      if (mirror) {
        ctx.translate(w, 0)
        ctx.scale(-1, 1)
      }
      ctx.drawImage(img, left + (iw - dw) * fx, (h - dh) * fy, dw, dh)
    })
    return pieces
  }

  function clearMosaic() {
    timeline?.kill()
    timeline = null
    if (!mosaic.value) return
    mosaic.value.style.visibility = 'hidden'
    if (picture.value) picture.value.style.visibility = ''
    for (const canvas of mosaic.value.querySelectorAll('canvas')) canvas.width = 0
  }

  function reveal(opening = false, direction = 1) {
    if (opening && opened) return
    const img = picture.value
    clearMosaic()
    if (!mounted || !img?.naturalWidth || !mosaic.value?.clientWidth) {
      if (mounted && img && !reduce.matches && !desktop.matches && (opening || opened)) {
        gsap.fromTo(img, {opacity: .35}, {opacity: 1, duration: .48, overwrite: true})
      }
      return
    }
    opened = true
    // Keep the reading area still while the carousel advances above it.
    if (stage.value.getBoundingClientRect().bottom <= 0) return
    const tiles = slice(img)
    mosaic.value.style.visibility = 'visible'
    if (opening) img.style.visibility = 'hidden'
    const aligned = { xPercent: 0, yPercent: 0, rotationY: 0, rotationX: 0, z: 0, opacity: 1, scale: 1.006 }
    const loose = {
      xPercent: i => (i % 6 - 2.5) * 16 - (opening ? 0 : 44 * direction),
      yPercent: i => (Math.floor(i / 6) - 2.5) * 15,
      rotationY: (opening ? 74 : -77) * direction,
      rotationX: i => (i % 3 - 1) * 16, z: i => (i % 4) * 38,
      opacity: 0, scale: .73,
    }
    timeline = gsap.fromTo(tiles, opening ? loose : aligned, {
      ...(opening ? aligned : loose),
      duration: opening ? .68 : .53, ease: opening ? 'power3.out' : 'power2.inOut',
      stagger: { grid: [6, 6], from: opening ? 'center' : direction > 0 ? 0 : 35, amount: .38 },
      onComplete: clearMosaic,
    })
  }

  function syncParticles() {
    stopParticles?.()
    stopParticles = null
    if (!reduce.matches && mounted && !document.hidden && dust.value) {
      stopParticles = paintFireflies(dust.value, () => [x, y])
    }
  }
  function pointer(e) {
    const box = stage.value.getBoundingClientRect()
    x = e.clientX / box.width - .5
    y = (e.clientY - box.top) / box.height - .5
    pan()
  }
  function resetPan() { x = 0; y = 0; pan() }
  function pan() {
    if (!desktop.matches) return
    gsap.to(stage.value.querySelector('.lens'), {
      x: -x * 22, y: -y * 14, duration: 1.2, overwrite: 'auto', ease: 'power3.out',
    })
  }
  function setup() {
    context?.revert()
    clearMosaic()
    syncParticles()
    const root = stage.value
    const lens = root.querySelector('.lens')
    gsap.killTweensOf(lens)
    gsap.set(lens, { clearProps: 'transform' })
    if (!desktop.matches) return
    context = gsap.context(() => {
      const scroll = gsap.timeline({ scrollTrigger: {
        trigger: root, start: 'top top', end: 'bottom top', scrub: .45, invalidateOnRefresh: true,
      } })
      scroll.to('.scene', { scale: 1.09, '--shade': .18, ease: 'none' }, 0)
        .to('.intro', { yPercent: -40, opacity: 0, ease: 'power2.in' }, 0)
        .to('.hero-foot', { autoAlpha: 0, y: -16, duration: .1, ease: 'none' }, .32)
      if (!opened) {
        gsap.from('h1 span', { opacity: 0, y: 35, rotation: -7, duration: .85, stagger: .061, ease: 'power3.out' })
        gsap.from('.ink-line path', { strokeDashoffset: 1, duration: 1.2, ease: 'power2.inOut', delay: .32 })
      }
    }, root)
  }

  function mount() {
    if (mounted) return
    mounted = true
    reduce.addEventListener('change', syncParticles)
    desktop.addEventListener('change', setup)
    document.addEventListener('visibilitychange', syncParticles)
    setup()
  }
  function stop() {
    if (!mounted) return
    mounted = false
    reduce.removeEventListener('change', syncParticles)
    if (picture.value) gsap.killTweensOf(picture.value)
    desktop.removeEventListener('change', setup)
    document.removeEventListener('visibilitychange', syncParticles)
    stopParticles?.()
    context?.revert()
    if (stage.value) gsap.killTweensOf(stage.value.querySelector('.lens'))
    clearMosaic()
  }
  onMounted(mount)
  onActivated(mount)
  onDeactivated(stop)
  onBeforeUnmount(stop)
  return { stage, picture, mosaic, dust, pointer, resetPan, reveal }
}
