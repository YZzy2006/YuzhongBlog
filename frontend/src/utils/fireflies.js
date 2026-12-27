// Use two cached halos. Flight and brightness have independent phases.
export function paintFireflies(canvas, pointer) {
  const ctx = canvas.getContext('2d')
  if (!ctx) return () => {}
  const lights = ['#aeffaf', '#ffda77'].map(color => {
    const sprite = document.createElement('canvas')
    sprite.width = sprite.height = 64
    const brush = sprite.getContext('2d')
    const glow = brush.createRadialGradient(32,32,0,32,32,32)
    glow.addColorStop(0, '#ffffe1')
    glow.addColorStop(.09, '#ffffdd')
    glow.addColorStop(.15, color + 'd8')
    glow.addColorStop(.37, color + '60')
    glow.addColorStop(1, color + '00')
    brush.fillStyle = glow
    brush.fillRect(0,0,64,64)
    return sprite
  })
  const swarm = Array.from({ length: 58 }, (_, i) => ({
    u: Math.random(), v: Math.random(), z: Math.random(),
    phase: Math.random() * 6.28, speed: .16 + Math.random() * .24,
    pulse: .8 + Math.random() * 1.25, light: lights[i % 3 ? 0 : 1],
  }))
  let frame, last = 0, wind = 0, lift = 0
  const resize = new ResizeObserver(() => {
    canvas.width = canvas.clientWidth
    canvas.height = canvas.clientHeight
  })
  resize.observe(canvas)
  function draw(ms) {
    frame = requestAnimationFrame(draw)
    if (ms - last < 33) return
    last = ms
    const [x,y] = pointer()
    wind += (x - wind) * .04
    lift += (y - lift) * .04
    const { width, height } = canvas
    ctx.clearRect(0, 0, width, height)
    for (let i = 0; i < (width < 769 ? 21 : swarm.length); i++) {
      const p = swarm[i]
      const a = p.phase + ms * p.speed / 1000
      const flicker = .5 + .5 * Math.sin(ms * p.pulse / 1000 + p.phase)
      const size = (12 + 34 * p.z ** 2) * (.65 + .35 * flicker)
      const px = width * (p.u + .06 * Math.cos(a)) + p.z * wind * 70
      const py = height * (p.v + .09 * Math.sin(a * 1.39)) + p.z * lift * 55
      ctx.globalAlpha = .12 + .86 * flicker
      ctx.drawImage(p.light, px - size / 2, py - size / 2, size, size)
    }
  }
  frame = requestAnimationFrame(draw)
  return () => {
    cancelAnimationFrame(frame)
    resize.disconnect()
    ctx.clearRect(0, 0, canvas.width, canvas.height)
  }
}
