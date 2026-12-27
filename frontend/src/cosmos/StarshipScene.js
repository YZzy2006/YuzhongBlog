import * as T from 'three'
import { group, halo, texture } from './Stage'
import plating from '../assets/realm/panels.webp'
import { escort } from './Shipyard'
import { mothership } from './Mothership'
import { spaceElevator } from './SpaceElevator'
import { orbitalSky } from './OrbitalSky'

function formation(fleet,panels,compact){
  const original=group(fleet)
  escort(original,panels,compact)
  original.children.forEach(obj=>{obj.castShadow=false})
  const map=texture(128,32,ctx=>{
    const g=ctx.createLinearGradient(0,0,128,0)
    g.addColorStop(0,'#006cff00')
    g.addColorStop(.7,'#15caff77')
    g.addColorStop(1,'#ecffff')
    ctx.fillStyle=g
    ctx.beginPath()
    ctx.moveTo(0,16)
    ctx.lineTo(128,1)
    ctx.lineTo(128,31)
    ctx.closePath()
    ctx.fill()
  })
  const mat=new T.SpriteMaterial({map,blending:T.AdditiveBlending,transparent:true,depthWrite:false})
  const stations=[[1.42,-2.29,6.06],[4.61,-1.534,4.32],[6.52,2.42,-4.54],[2.39,2.03,-5.91],[.19,4.95,-3.47]]
  const wing=stations.map(([x,y,z],i)=>{
    const vessel=i?original.clone():original
    if(i)fleet.add(vessel)
    vessel.scale.setScalar(.148)
    return {vessel,x,y,z}
  })
  // Attach the plumes after the shared escort meshes have been cloned.
  for(const w of wing)w.trails=[-1,1].map(s=>halo(w.vessel,mat,-6.5,0,s*1.73,1))
  const direction=new T.Vector3()
  return (t,charge,jump)=>{
    direction.set(1,0,0).applyQuaternion(fleet.quaternion)
    mat.rotation=Math.atan2(direction.y,direction.x)
    const projected=Math.hypot(direction.x,direction.y)
    for(const [i,{vessel,x,y,z,trails}] of wing.entries()){
      const spread=T.MathUtils.smoothstep(charge,.05*i,.66+.05*i)
      vessel.position.set(x+.36*Math.sin(t*.29+i)+spread*(1.25-i*.32),y+.19*Math.sin(t*.53+i)+Math.sign(y)*.43*spread,z*(1+.11*spread))
      vessel.rotation.set(Math.sin(t*.46+i)*.095+Math.sign(z)*.15*spread,.038*Math.cos(t*.48+i),.04*Math.sin(t*.34+i))
      for(const trail of trails){
        trail.position.x=-6.1-2.3*jump
        trail.scale.set(projected*(3.26+4.6*jump),1.32+.26*spread,1)
      }
    }
  }
}

export function starshipScene(scene,camera,renderer,invalidate,software){
  const compact=software || (navigator.deviceMemory && navigator.deviceMemory<=4)
  const orbit=group(scene),fleet=group(orbit),ship=group(fleet)
  scene.add(new T.HemisphereLight(0xbddfff,0x4979ae,.82))
  const sun=new T.DirectionalLight(0xffe8cb,3.4)
  sun.position.set(6,11,-8)
  scene.add(sun)
  renderer.shadowMap.enabled=!compact
  renderer.shadowMap.type=T.BasicShadowMap
  renderer.shadowMap.autoUpdate=false
  sun.castShadow=!compact
  let lastShadow=-1
  sun.shadow.mapSize.set(1024,1024)
  Object.assign(sun.shadow.camera,{left:-10,right:10,bottom:-10,top:10,near:.4,far:30})
  sun.shadow.normalBias=.022
  sun.shadow.bias=-.00016
  const rim=new T.DirectionalLight(0x79c4ff,1.31)
  rim.position.set(-6,2,4)
  scene.add(rim)
  const fill=new T.DirectionalLight(0xffefd7,1.14)
  fill.position.set(6,1,4)
  scene.add(fill)
  const sky=orbitalSky(scene,camera)
  let elevator,station=false,lift=0,ride=0,heading=0,closeup=1
  const panels=new T.TextureLoader().load(plating,invalidate)
  const fly=mothership(ship,panels,compact)
  const escorts=formation(fleet,panels,compact)
  const points={
    article:group(ship,-6.51,3.69,.82),project:group(ship,3.06,3.34,-.37),
    album:group(ship,-3.41,-4.38,2.8),moment:group(ship,5.53,-3.13,.547),
    song:group(ship,-6.747,.12,4.15),notice:group(ship,7.76,2.73,-1.65)
  }
  const homeYaw=-.91, homePitch=.197
  let yaw=homeYaw,pitch=homePitch,zoom=1,phase=0,boost=false
  let chaseYaw=1,chasePitch=.129,chaseZoom=1
  const limits=[]
  for(const [x,w,h,y] of [[-9.6,1.95,1.89,0],[-7.98,3.47,3.45,0],[-3.56,.2,5.58,0],[-3.61,5.62,.2,0],[6.9,2.53,2.41,0],[10,.943,.943,0]]){
    for(const s of [-1,1])for(const k of [-1,1])limits.push(new T.Vector3(x,y+h*k,w*s))
  }
  const corner=new T.Vector3()
  function distance(){
    let fit=0
    for(const p of limits){
      corner.copy(p).applyQuaternion(fleet.quaternion).add(fleet.position)
      fit=Math.max(fit,corner.z+Math.max(Math.abs(corner.x)/camera.aspect,Math.abs(corner.y))*3.53)
    }
    return Math.max(22.5,33.12/camera.aspect,fit)
  }
  function action(cmd,a,b){
    if(cmd==='lift'){
      station=a
      if(station && !elevator)elevator=spaceElevator(scene,panels,compact)
    }
    if(station){
      if(cmd==='drag')heading+=a*.009
      if(cmd==='zoom')closeup=T.MathUtils.clamp(closeup*a,.67,1.235)
      return
    }
    if(cmd==='boost'){
      // Start behind the engines even after a full orbit. Keep the cruise view intact.
      if(a && !boost && phase===0){
        chaseYaw=1+Math.round((yaw-1)/(2*Math.PI))*2*Math.PI
        chasePitch=.129
        chaseZoom=1
      }
      boost=a
    }
    if(boost){
      if(cmd==='drag'){chaseYaw+=a*.009;chasePitch=T.MathUtils.clamp(chasePitch+b*.006,-1.38,1.38)}
      if(cmd==='zoom')chaseZoom=T.MathUtils.clamp(chaseZoom*a,.48,1.55)
      return
    }
    if(cmd==='drag'){yaw+=a*.009;pitch=T.MathUtils.clamp(pitch+b*.006,-1.38,1.38)}
    if(cmd==='reset'){yaw=homeYaw;pitch=homePitch;zoom=1;heading=0;closeup=1}
    if(cmd==='zoom')zoom=T.MathUtils.clamp(zoom*a,.48,1.55)
  }
  function update(t,dt,reduce,instant){
    const blend=reduce||instant?1:1-Math.exp(-dt*8)
    phase=reduce?Number(boost):T.MathUtils.clamp(phase+dt*(boost ? .44 : -.78),0,1)
    const charge=T.MathUtils.smoothstep(phase,0,.63)
    const turn=T.MathUtils.smootherstep(phase,.087,.804)
    const jump=T.MathUtils.smoothstep(phase,.59,.96)
    const burst=reduce||!boost?0:Math.exp(-Math.pow((phase-.79)*17,2))
    const targetYaw=T.MathUtils.lerp(yaw,chaseYaw,turn)+Math.sin(t*.21)*.035
    fleet.rotation.y+=(targetYaw-fleet.rotation.y)*blend
    fleet.rotation.x+=(T.MathUtils.lerp(pitch,chasePitch,turn)-fleet.rotation.x)*blend
    fleet.rotation.z=-.174+Math.sin(t*.38)*.016+turn*.224
    fleet.position.set(-.712+1.94*turn,.012+.084*Math.sin(t*.56),0)
    sky(t,fleet.rotation.y,jump,burst)
    fly(t,charge,jump)
    escorts(t,charge,jump)
    lift=reduce?Number(station):T.MathUtils.clamp(lift+dt*(station ? .78 : -1.25),0,1)
    const dock=T.MathUtils.smootherstep(lift,0,1)
    if(!reduce&&station)ride+=dt
    const viewZoom=T.MathUtils.lerp(zoom,chaseZoom,turn)
    const targetZ=distance()*T.MathUtils.lerp(viewZoom,1,dock)*(1+.082*jump)
    camera.position.z+=(targetZ-camera.position.z)*(dt===0?1:blend)
    // A tall phone in panorama mode can put the fleet beyond the default far plane.
    if(camera.position.z+32>camera.far){
      camera.far=camera.position.z+100
      camera.updateProjectionMatrix()
    }
    const halfHeight=camera.position.z*Math.tan(camera.fov*Math.PI/360)
    orbit.scale.setScalar(1.021-.573*dock)
    orbit.position.set(dock*halfHeight*camera.aspect*.45,-dock*halfHeight*.16,0)
    elevator?.(camera,dock,ride,heading,closeup)
    camera.lookAt(0,0,0)
    if(!compact && (reduce || t-lastShadow>.075)){
      renderer.shadowMap.needsUpdate=true
      lastShadow=t
    }
    return station || boost || lift>0 || phase>0 || Math.abs(targetYaw-fleet.rotation.y)>.002
      || Math.abs(pitch-fleet.rotation.x)>.002 || Math.abs(camera.position.z-targetZ)>.015
  }
  return {points,action,update,staticWhenReduced:true,maxStep:.4}
}
