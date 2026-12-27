import * as T from 'three'
import { group,mesh,rod,glowMaterial } from './Stage'
import courier from '../assets/realm/courier.svg'
import { buildCrossing, buildQuays, ferry, riverLights } from './PaperCraft'
import cityMap from '../assets/realm/paper-map.webp'
import mountains from '../assets/realm/paper-skyline.webp'
import flowers from '../assets/realm/paper-blossom.webp'

const fronts=import.meta.glob('../assets/realm/lane*.webp',{eager:true,import:'default'})
const addresses={
  article:[-6.3,-3.9,0,4.25,.23], project:[6.1,-3.9,4,4.4,-.19],
  album:[-8.3,.3,2,3.6,.37], moment:[8.2,.45,5,3.85,-.42],
  song:[-6.4,4.4,1,3.8,.3], notice:[6.35,4.5,3,3.6,-.36]
}
export function paperScene(scene,camera,renderer,invalidate,software){
  camera.near=.28
  camera.updateProjectionMatrix()
  scene.add(new T.HemisphereLight(0xfff5df,0xc8e4fa,1.68))
  const light=new T.DirectionalLight(0xffdb9e,2.05)
  light.position.set(-9,12,7)
  light.castShadow=true
  Object.assign(light.shadow.camera,{left:-16,right:16,top:15,bottom:-15,near:.2,far:55})
  light.shadow.mapSize.set(1024,1024)
  light.shadow.bias=-.00025
  light.shadow.normalBias=.012
  scene.add(light)
  renderer.shadowMap.enabled=true
  renderer.shadowMap.type=T.BasicShadowMap
  renderer.shadowMap.autoUpdate=false
  let shadowsDirty=true
  const loader=new T.TextureLoader()
  function print(src){
    const tex=loader.load(src,()=>{shadowsDirty=true;invalidate()})
    tex.colorSpace=T.SRGBColorSpace
    tex.anisotropy=software ? 1 : 2
    return tex
  }
  const material=color=>new T.MeshLambertMaterial({color})
  const brass=material(0x9b6742), ink=material(0x243946), paper=material(0xe9c789)
  const glow=glowMaterial()
  const map=new T.MeshLambertMaterial({map:print(cityMap)})
  const floor=mesh(scene,new T.PlaneGeometry(22,13.75),map)
  floor.rotation.x=-Math.PI/2
  floor.receiveShadow=true
  for(const i of [1,2,3,4]){
    const cover=i===4
    const board=mesh(scene,new T.BoxGeometry(cover?22.26:22,.08,cover?14:13.75),cover?ink:i%2?paper:brass,0,-.044-(i-1)*.075,0)
    board.rotation.y=(i%3-1)*.006
  }
  const inks=new Map()
  function cutout(parent,src,w,h){
    if(!inks.has(src)){
      const tex=print(src)
      inks.set(src,new T.MeshLambertMaterial({map:tex,side:T.DoubleSide,alphaTest:.53}))
    }
    const flat=mesh(parent,new T.PlaneGeometry(w,h),inks.get(src),0,h/2,0)
    flat.castShadow=src!==courier
    return flat
  }
  const points={}, hinges=[], facades=[]
  const house=(x,z,i,h,angle,kind)=>{
    const foot=group(scene,x,.018,z)
    foot.rotation.y=angle
    const hinge=group(foot)
    const w=h*[.88,.53,.91,.71,.74,.72][i]
    facades.push({foot,width:w})
    cutout(hinge,fronts['../assets/realm/lane'+i+'.webp'],w,h)
    mesh(foot,new T.BoxGeometry(w*.94,.043,.17),brass)
    const brace=rod(foot,[0,0,0],[0,1,0],.044,paper)
    hinges.push({hinge,brace,h,delay:(z+6)*.045})
    if(kind) points[kind]=group(hinge,0,h*.23,.16)
  }
  for(const [k,args] of Object.entries(addresses))house(...args,k)
  for(const args of [[-9.3,-4.7,5,3.5,.34],[-3.6,-5.45,1,5.4,.15],[3.4,-5.3,2,3.4,-.14],[8.95,-4.65,0,3.1,-.4],[-4.7,-.7,3,2.95,.16],[4.8,-.7,0,2.8,-.2],[-9.4,3.7,4,2.45,.34],[9.34,4,2,2.5,-.54]])house(...args)
  const fixtures=group(scene)
  const ridge = mesh(fixtures,new T.PlaneGeometry(14.4,4.8),new T.MeshBasicMaterial({
    map:print(mountains),side:T.DoubleSide,alphaTest:.5
  }),0,2.4,-6.67)
  ridge.rotation.y=.012
  const treePrint = new T.MeshLambertMaterial({
    map:print(flowers),side:T.DoubleSide,alphaTest:.43
  })
  const treeGeometry=new T.PlaneGeometry(1,1)
  for(const [x,z,h,yaw] of [
    [-8,-5.8,3.4,.2],[-2.5,-4.64,2.68,.6],[2.17,-5.16,3.16,-.16],
    [8.02,-3.72,3.54,-.36],[-6.46,.5,2.64,.24],[6.36,.4,2.55,-.2],
    [-9.72,2.18,3.14,.5],[9.88,2.23,2.68,-.6],
    [-4.37,4.63,2.28,.13],[4.62,4.6,2.2,-.42],
    [-8.86,5.82,2.12,.6],[8.12,5.55,2.26,-.4]
  ]) {
    const foot=group(fixtures,x,0,z)
    facades.push({foot,width:h})
    const tree=mesh(foot,treeGeometry,treePrint,0,h/2,0)
    tree.rotation.y=yaw
    tree.scale.set(h*(x<0 ? -1.24 : 1.3),h,1)
    tree.castShadow=true
  }
  buildQuays(fixtures,glow)
  const lanterns=riverLights(fixtures,glow)
  const boats=[
    ferry(fixtures,glow,-.65,5.13,-1.96),
    ferry(fixtures,glow,.62,.12,-1.12),
    ferry(fixtures,glow,-.4,-4.72,1.6)
  ]
  const crossings=[-2.1,2.65]
  const crossing=group(fixtures,0,.008,crossings[0])
  buildCrossing(crossing)
  const second=crossing.clone()
  second.position.z=crossings[1]
  fixtures.add(second)
  const glows=[]
  fixtures.traverse(part=>{ if(part.isSprite)glows.push(part) })
  const person=group(scene,0,.7,2.65), pivot=group(person)
  cutout(pivot,courier,1.55,2.32)
  const seal=mesh(person,new T.CylinderGeometry(.6,.62,.035,40),material(0xbe3829))
  mesh(person,new T.TorusGeometry(.52,.018,6,42),paper,0,.025,0).rotation.x=Math.PI/2
  const path=[]
  let angle=0, pitch=.78, distance=25, view='map', fold=0, targetFold=1
  let turn=0, lift=0, zoom=1
  const focus=new T.Vector3(0,1,0), aim=focus.clone()
  // Lower only the foreground paper pieces that cross the street camera's
  // line of sight. Each pivot is at ground level, so the base stays attached.
  let occlusionChanged=false
  function clearSight(p,near,speed) {
    const dx=camera.position.x-p.x, dz=camera.position.z-p.z
    const range=Math.hypot(dx,dz) || 1
    for(const {foot,width} of facades) {
      const x=foot.position.x-p.x, z=foot.position.z-p.z
      const along=(x*dx+z*dz)/range, across=Math.abs(x*dz-z*dx)/range
      const blocks=near && along>.15 && along<range+.25 && across<width*.53+.75
      const target=blocks ? .025 : 1
      if(foot.scale.y===target) continue
      const delta=target-foot.scale.y
      occlusionChanged=true
      foot.scale.y=Math.abs(delta)<.002 ? target : foot.scale.y+delta*Math.min(1,speed*2.5)
    }
  }
  function deliver(kind){
    const [x,z]=addresses[kind]
    const endZ=z+.92
    const lane= Math.sign(x)*3.45
    const p=person.position
    path.length=0
    if(Math.sign(p.x)!==Math.sign(x) || Math.abs(p.x)<3.45){
      const crossing=Math.abs(p.x)<3.45 ? p.z : crossings[+(endZ+p.z>0)]
      if(Math.abs(p.x)>=3.45) path.push([Math.sign(p.x)*3.45,p.z],[Math.sign(p.x)*3.45,crossing])
      path.push([lane,crossing])
    } else path.push([lane,p.z])
    path.push([lane,endZ],[x,endZ])
  }
  function action(cmd,a,b){
    if(cmd==='visit'){deliver(a);targetFold=1}
    if(cmd==='view'){view=a;turn=0;lift=0;zoom=1}
    if(cmd==='drag'){turn=T.MathUtils.clamp(turn-a*.005,-1.15,1.15);lift=T.MathUtils.clamp(lift+b*.004,-.18,.55)}
    if(cmd==='flat') targetFold=a?0:1
    if(cmd==='zoom') zoom=T.MathUtils.clamp(zoom*a,.65,1.23)
  }
  function update(t,dt,reduce,instant){
    const speed=reduce||instant?1:1-Math.exp(-dt*7)
    const before=fold
    fold=reduce?targetFold:stepToward(fold,targetFold,dt*.91)
    if(instant || fold!==before) for(const {hinge,brace,h,delay} of hinges){
      const k=reduce?fold:T.MathUtils.smoothstep(fold,delay,delay+.47)
      const r=(1-k)*-Math.PI*.49
      hinge.rotation.x=r
      brace.rotation.x=r+.44
      brace.position.set(0,h*.23*Math.cos(r),h*.23*Math.sin(r)-h*.106)
      brace.scale.y=h*.52
      brace.visible=k>.68
    }
    const liftRatio=T.MathUtils.smoothstep(fold,0,.62)
    fixtures.visible=liftRatio>.06
    fixtures.scale.y=.018+.982*liftRatio
    lanterns.position.set(.077*Math.cos(t*.57),.016,.12*Math.sin(t*.71))
    boats.forEach((boat,i)=>{
      boat.position.y=.031+.012*Math.sin(t*1.65+i*2)
      boat.rotation.x=.021*Math.cos(t*1.65+i)
    })
    if(instant || fold!==before) for(const part of glows) part.visible=liftRatio>.55
    const p=person.position
    while(path.length){
      const [x,z]=path[0]
      const d=Math.hypot(x-p.x,z-p.z)
      if(!reduce && d>dt*7.6){
        p.x+=(x-p.x)*dt*7.6/d
        p.z+=(z-p.z)*dt*7.6/d
        break
      }
      p.x=x;p.z=z;path.shift()
    }
    p.y=.046+.664*liftRatio*(1-T.MathUtils.smoothstep(Math.abs(p.x),2.5,3.35))
    pivot.position.y=path.length?.05+Math.abs(Math.sin(t*16))*.085:.025
    pivot.rotation.z=path.length?Math.sin(t*16)*.055:0
    pivot.rotation.x=-1.56*(1-T.MathUtils.smoothstep(fold,.35,1))
    seal.visible=fold>.3
    const mapView=view==='map', near=view==='street'
    if(!mapView && camera.aspect>1.16){
      const margin=renderer.domElement.closest('.wide') ? 0 : .15
      camera.setViewOffset(camera.aspect*1000,1000,-camera.aspect*1000*margin,0,camera.aspect*1000,1000)
    } else if(camera.view?.enabled)camera.clearViewOffset()
    const range=mapView?Math.max(25.6,38.2/camera.aspect+4.65):near?7.5:13.6
    aim.set(0,1.05,0)
    if(near) aim.set(p.x,p.y+1.43,p.z-.4)
    if(view==='bridge')aim.set(0,1.55,.85)
    const moving=focus.distanceToSquared(aim)>1e-5
    focus.lerp(aim,speed)
    const streetAngle=T.MathUtils.clamp(-p.x*.065,-.48,.48)
    const yawDelta=(mapView?-.065:near?streetAngle:-.53)+turn-angle
    const pitchDelta=T.MathUtils.clamp((mapView?.83:near?.255:.195)+lift,.06,1.42)-pitch
    angle+=yawDelta*speed
    pivot.rotation.y=angle*.8
    pitch+=pitchDelta*speed
    distance+=(range*zoom-distance)*speed
    camera.position.setFromSphericalCoords(distance,Math.PI/2-pitch,angle).add(focus)
    camera.lookAt(focus)
    occlusionChanged=false
    clearSight(p,near,speed)
    // Only refresh the static city shadow once the paper has stopped moving.
    shadowsDirty ||= before!==fold || occlusionChanged
    if(instant || (shadowsDirty && fold===targetFold && (reduce || !occlusionChanged))){
      renderer.shadowMap.needsUpdate=true
      shadowsDirty=false
    }
    return moving || !!path.length || occlusionChanged || fold!==targetFold ||
      Math.abs(yawDelta)+Math.abs(pitchDelta)>.001 || Math.abs(distance-range*zoom)>.01
  }
  return {points,action,update,staticWhenReduced:true}
}
function stepToward(a,b,s){return a<b?Math.min(a+s,b):Math.max(a-s,b)}
