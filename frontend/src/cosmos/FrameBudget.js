// Keep a bounded drawing buffer even on HiDPI and ultrawide screens.
export function pixelRatio(width,height,dpr,pixels) {
  return Math.min(dpr,1.65,1920/Math.max(width,height),Math.sqrt(pixels/(width*height)))
}

// Software rasterizers cannot handle the same geometry as a GPU, even at low resolution.
export function softwareGL(renderer) {
  const gl=renderer.getContext()
  const info=gl.getExtension('WEBGL_debug_renderer_info')
  return !!info && /swiftshader|llvmpipe|software rasterizer|microsoft basic render|lavapipe/i.test(gl.getParameter(info.UNMASKED_RENDERER_WEBGL))
}

export function frameBudget(maxPixels) {
  let slow=0,fast=0,level=0
  return {
    get pixels(){ return maxPixels*.65**level },
    sample(ms) {
      slow=ms>42 ? slow+1 : Math.max(0,slow-1)
      fast=ms<22 ? fast+1 : 0
      // A single shader compilation or a resize should not change quality.
      if(slow>=6 && level<3) level++
      else if(fast>=120 && level>0) level--
      else return false
      slow=fast=0
      return true
    }
  }
}

// One scheduled callback per visible scene. Static scenes wake on input, resize or asset load.
export function frameLoop(host,draw) {
  const reduce=matchMedia('(prefers-reduced-motion: reduce)')
  let frame=0,visible=false,disposed=false,last=0,due=0,dirty=true
  function schedule(){
    if(!frame && visible && !document.hidden && !disposed) frame=requestAnimationFrame(tick)
  }
  function invalidate(){ dirty=true; schedule() }
  function tick(ms){
    frame=0
    // Coalesce high-frequency pointer events, but wake early from idle cadence.
    if(ms<due-1 && (!dirty || ms-last<10)){ schedule(); return }
    const gap=last ? ms-last : 0
    const wasDirty=dirty
    dirty=false
    last=ms
    const fps=draw(ms,gap,reduce.matches,wasDirty)
    if(fps>0){
      const step=1000/fps
      due=wasDirty || ms-due>=step ? ms+step : due+step
      schedule()
    } else last=0
  }
  function resume(){
    cancelAnimationFrame(frame)
    frame=last=due=0
    invalidate()
  }
  const io=new IntersectionObserver(([entry])=>{visible=entry.isIntersecting;resume()})
  const ro=new ResizeObserver(invalidate)
  io.observe(host)
  ro.observe(host)
  document.addEventListener('visibilitychange',resume)
  reduce.addEventListener('change',resume)
  return {invalidate,dispose(){
    disposed=true
    cancelAnimationFrame(frame)
    ro.disconnect()
    io.disconnect()
    document.removeEventListener('visibilitychange',resume)
    reduce.removeEventListener('change',resume)
  }}
}
