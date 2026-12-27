import * as T from 'three'
import { frameLoop, frameBudget, pixelRatio, softwareGL } from './FrameBudget.js'

// One canvas, render loop and camera per mounted scene. Labels use the same world transforms as the artwork.
export function mountStage(host, makeScene, labels, onFallback) {
  const renderer = new T.WebGLRenderer({ alpha:true })
  const canvas=renderer.domElement
  host.append(canvas)
  const scene=new T.Scene(), camera=new T.PerspectiveCamera(34,1,.1,135)
  const software=softwareGL(renderer)
  const budget=frameBudget(software ? 540000 : 1600000)
  let stage,loop
  try {
    stage=makeScene(scene,camera,renderer,()=>loop?.invalidate(),software)
    // Queue shader compilation before the first frame needs their results.
    renderer.compile(scene,camera)
  } catch(error){
    renderer.dispose()
    renderer.forceContextLoss()
    canvas.remove()
    throw error
  }
  const projected=new T.Vector3()
  let elapsed=0, started=false, width=0, height=0, lastFps=0, ratio=0
  function draw(ms,gap,reduced,dirty) {
    const w=dirty ? host.clientWidth : width, h=dirty ? host.clientHeight : height
    if(!w||!h) return 0
    if(lastFps>30 && gap>0) budget.sample(gap)
    if(w!==width || h!==height){
      width=w
      height=h
      camera.aspect=w/h
      camera.updateProjectionMatrix()
    }
    const dt=Math.min(stage.maxStep||.12,gap/1000)
    if(!reduced) elapsed+=dt
    const moving=stage.update(elapsed,dt,reduced,!started)
    started=true
    // Restore detail once the camera rests, even after a slow drag.
    const idle=moving===false || reduced
    const pixels=idle ? Math.max(budget.pixels,software ? 840000 : 1300000) : budget.pixels
    const nextRatio=pixelRatio(w,h,devicePixelRatio,pixels)
    if(nextRatio!==ratio || canvas.width!==Math.floor(w*ratio) || canvas.height!==Math.floor(h*ratio)){
      ratio=nextRatio
      renderer.setDrawingBufferSize(w,h,ratio)
    }
    renderer.render(scene,camera)
    for (const [kind,point] of Object.entries(stage.points)){
      const el=labels.get(kind)
      // With reduced motion, data can arrive after the only rendered frame.
      if(!el || (!reduced && el.style.display==='none')) continue
      projected.setFromMatrixPosition(point.matrixWorld).project(camera)
      const {x,y,z}=projected
      const hidden=z>1||z< -1||Math.abs(x)>.97||Math.abs(y)>.97
      if(el.hidden!==hidden) el.hidden=hidden
      if(hidden)continue
      const left=Math.round(T.MathUtils.clamp((.5+x*.5)*w,36,w-36))+'px'
      const top=Math.round(T.MathUtils.clamp((.5-y*.5)*h,18,h-18))+'px'
      if(el.style.left!==left)el.style.left=left
      if(el.style.top!==top)el.style.top=top
    }
    lastFps=idle ? (software ? 15 : 30) : 60
    if(reduced && stage.staticWhenReduced) return 0
    return lastFps
  }
  loop=frameLoop(host,draw)
  canvas.addEventListener('webglcontextlost',onFallback)
  return {
    action(...args){ stage.action(...args); loop.invalidate() },
    destroy(){
      loop.dispose()
      canvas.removeEventListener('webglcontextlost',onFallback)
      const assets=new Set()
      scene.traverse(o=>{
        if(o.shadow) o.shadow.dispose()
        if(o.isInstancedMesh) o.dispose()
        if(o.geometry) assets.add(o.geometry)
        if(o.material) for(const mat of [o.material].flat()){
          assets.add(mat)
          if(mat.map) assets.add(mat.map)
        }
      })
      for(const a of assets) a.dispose()
      renderer.dispose()
      renderer.forceContextLoss()
      canvas.remove()
    }
  }
}
export function group(parent,x=0,y=0,z=0){
  const g=new T.Group()
  g.position.set(x,y,z)
  parent.add(g)
  return g
}
export function mesh(parent,geometry,material,x=0,y=0,z=0){
  const m=new T.Mesh(geometry,material)
  m.position.set(x,y,z)
  parent.add(m)
  return m
}
export function rod(parent,start,end,radius,material){
  const a=new T.Vector3(...start), b=new T.Vector3(...end)
  const obj=mesh(parent,new T.CylinderGeometry(radius,radius,a.distanceTo(b),7),material)
  obj.position.lerpVectors(a,b,.5)
  obj.quaternion.setFromUnitVectors(new T.Vector3(0,1,0),b.sub(a).normalize())
  return obj
}
export function texture(width,height,paint){
  const canvas=document.createElement('canvas')
  canvas.width=width
  canvas.height=height
  paint(canvas.getContext('2d'),width,height)
  const map=new T.CanvasTexture(canvas)
  map.colorSpace=T.SRGBColorSpace
  map.anisotropy=4
  return map
}
export function glowMaterial(){
  const map=texture(96,96,ctx=>{
    const g=ctx.createRadialGradient(48,48,0,48,48,48)
    g.addColorStop(0,'#fffbd1')
    g.addColorStop(.12,'#ffda82bf')
    g.addColorStop(.44,'#ff9d413f')
    g.addColorStop(1,'#ff830000')
    ctx.fillStyle=g
    ctx.fillRect(0,0,96,96)
  })
  return new T.SpriteMaterial({map,transparent:true,blending:T.AdditiveBlending,depthWrite:false})
}
export function halo(parent,material,x,y,z,size){
  const s=new T.Sprite(material)
  s.position.set(x,y,z)
  s.scale.setScalar(size)
  parent.add(s)
  return s
}
