import * as T from 'three'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'
import { checkpoints, finish, gaps, hurdles, posts, postX } from './skyRace'

const white = 0xfff8e7, teal=0x12bfb8, pink=0xfa4779, orange=0xffb33c, navy=0x253864
export function skyTrack(canvas) {
  const renderer = new T.WebGLRenderer({ canvas, antialias:true, alpha:true })
  const scene = new T.Scene()
  const camera = new T.PerspectiveCamera(54,1,.1,115)
  scene.fog = new T.Fog(0xbbeaff,22,74)
  scene.add(new T.HemisphereLight(0xfffdff,0xb6aeff,1.95))
  const sunlight = new T.DirectionalLight(0xffe6bf,2.25)
  sunlight.position.set(-8,14,6)
  scene.add(sunlight)
  const materials = new Map()
  const sphere = new T.SphereGeometry(1,20,14)
  const tube = new T.CylinderGeometry(1,1,1,24)
  const cube = new T.BoxGeometry()
  function add(parent,geo,c,x,y,z,w=1,h=1,d=1) {
    if (!materials.has(c)) materials.set(c,new T.MeshStandardMaterial({color:c,roughness:.55}))
    const part = new T.Mesh(geo,materials.get(c))
    part.position.set(x,y,z)
    part.scale.set(w,h,d)
    parent.add(part)
    return part
  }
  function group(parent,x=0,y=0,z=0) {
    const g=new T.Group()
    parent.add(g)
    g.position.set(x,y,z)
    return g
  }
  const ball=(parent,...args)=>add(parent,sphere,...args)
  const box=(parent,...args)=>add(parent,cube,...args)
  const cylinder=(parent,c,x,y,z,r,h)=>add(parent,tube,c,x,y,z,r,h,r)
  const round=(parent,c,x,y,z,w,h,d,r)=>add(parent,new RoundedBoxGeometry(w,h,d,2,r),c,x,y,z)
  const fixed=group(scene)
  const rollers=[], pillars=[]
  const islands=[[ -6,gaps[0][0] ],[gaps[0][1],gaps[1][0]],[gaps[1][1],gaps[2][0]],[gaps[2][1],finish+9]]
  for (const [from,to] of islands) {
    const z=-(from+to)/2, len=to-from
    round(fixed,0x4664cb,0,-.77,z,9.6,1.05,len,.26)
    round(fixed,teal,0,-.2,z,9.5,.4,len,.12)
    for (const side of [-1,1]) {
      box(fixed,white,side*4.21,.014,z,.08,.018,len)
      for(let i=from;i<to;i+=3) {
        const size=Math.min(3,to-i)
        round(fixed,(Math.round((i-from)/3)%2?white:0xff8c56),side*4.55,.14,-i-size/2,.43,.44,size-.02,.11)
      }
    }
    for(let i=from+2;i<to-2;i+=4) {
      box(fixed,0x25d2c6,0,.006,-i,8.3,.01,1.95)
    }
    if (to<finish) box(fixed,orange,0,.015,-to+.28,8.45,.02,.53)
  }
  for(const s of checkpoints) {
    for(const dir of [-1,1]) {
      for (const offset of [0,.66]) box(fixed,white,dir*.46,.02,-s+offset,1.18,.025,.23).rotation.y=-dir*.52
      cylinder(fixed,navy,dir*4.56,1,-s,.052,1.9)
      box(fixed,orange,dir*5.02,1.66,-s,.9,.49,.06)
    }
  }
  for (const s of hurdles) {
    const roller=group(scene,0,.41,-s)
    cylinder(roller,pink,0,0,0,.34,8.85).rotation.z=Math.PI/2
    for(let i=-4;i<=4;i++) cylinder(roller,white,i,0,0,.347,.33).rotation.z=Math.PI/2
    box(roller,orange,0,.34,0,8.85,.03,.08)
    for (const side of [-1,1]) {
      round(fixed,0xffa135,side*4.43,.45,-s,.64,1.25,.95,.16)
      ball(fixed,pink,side*4.43,1.12,-s,.22,.22,.22)
    }
    rollers.push(roller)
  }
  for (const [s] of posts) {
    const g=group(scene,0,0,-s)
    cylinder(g,pink,0,1.07,0,.7,2.14)
    for (const y of [.24,1.57]) cylinder(g,white,0,y,0,.71,.24)
    ball(g,orange,0,2.13,0,.71,.23,.71)
    pillars.push(g)
  }
  for(const side of [-1,1]) {
    cylinder(fixed,0x704dd9,side*4.3,2.4,-finish,.37,4.8)
    ball(fixed,orange,side*4.3,5.4,-finish,.6,.6,.6)
  }
  round(fixed,0x7249c5,0,4.65,-finish,9.6,1.35,.82,.25)
  for(let i=0;i<18;i++) for(let j=0;j<2;j++) {
    const color=(i+j)%2 ? navy:white
    box(fixed,color,i*.46-3.91,.023,-finish+j*.46,.46,.02,.46)
    box(fixed,color,i*.46-3.91,4.42+j*.46,-finish+.414,.46,.46,.02)
  }
  // Distant cloud banks and hot air balloons, outside the play lane.
  for (let i=0;i<46;i++) {
    const x=(i%2?1:-1)*(11+9*Math.abs(Math.cos(i*45))), z=5-i*4.72
    const y=2.8*Math.sin(i*4)-3
    for(let j=0;j<3;j++) ball(fixed,0xf7faff,x+3*j-3,y,z,4.3,j===1?3.6:2.3,3.85)
    if(i%3===0) {
      const h=6+3*Math.sin(i*15)
      ball(fixed,[pink,orange,0x8874e6,teal][i%4],x,h,z,2.05,2.55,2.05)
      cylinder(fixed,white,x,h,z,2.07,.5)
      cylinder(fixed,navy,x,h-2.82,z,.52,.66)
      for(const side of [-1,1]) cylinder(fixed,navy,x+side*.4,h-2.34,z,.046,.82)
    }
  }
  // Batch static meshes by material and shape. Geometry is shared by all runners.
  const batches=new Map()
  for(const child of [...fixed.children]) {
    child.updateMatrix()
    const key=child.material.uuid+!!child.geometry.index
    if (!batches.has(key)) batches.set(key,{material:child.material,parts:[]})
    batches.get(key).parts.push(child.geometry.clone().applyMatrix4(child.matrix))
    if (child.geometry!==sphere && child.geometry!==cube && child.geometry!==tube) child.geometry.dispose()
  }
  fixed.clear()
  for(const {parts,material} of batches.values()) {
    fixed.add(new T.Mesh(mergeGeometries(parts),material))
    parts.forEach(g=>g.dispose())
  }
  batches.clear()

  function bunny(color,index) {
    const base=group(scene), pilot=group(base)
    const shadow=cylinder(base,0x138b94,0,.04,0,.48,.018)
    shadow.scale.z=.32
    const legs=[], arms=[], ears=[]
    ball(pilot,color,0,.57,0,.39,.44,.32)
    ball(pilot,color,0,1.13,0,.55,.49,.49)
    ball(pilot,navy,0,1.11,-.28,.475,.36,.275)
    for(const side of [-1,1]) {
      ball(pilot,0x76faf6,side*.17,1.14,-.535,.043,.093,.032)
      const ear=group(pilot,side*.215,1.46,0)
      ball(ear,color,0,.26,0,.125,.367,.112)
      ball(ear,pink,0,.29,-.077,.071,.26,.05)
      ears.push(ear)
      const leg=group(pilot,side*.19,.38,0)
      ball(leg,navy,0,-.205,-.04,.143,.175,.198)
      legs.push(leg)
      const arm=group(pilot,side*.36,.72,0)
      ball(arm,color,side*.085,-.135,0,.125,.242,.127)
      ball(arm,orange,side*.133,-.32,0,.133,.13,.134)
      arms.push(arm)
    }
    cylinder(pilot,index ? navy:pink,0,.79,0,.38,.15)
    round(pilot,index?white:orange,0,.57,.308,.43,.4,.205,.08)
    ball(pilot,white,0,.55,.416,.09,.09,.06)
    return {base,pilot,legs,arms,ears,shadow}
  }
  const actors=[white,0xff86a0,0xb4f850,0xab9bff,0xffbc35].map(bunny)
  function resize() {
    const width=canvas.clientWidth,height=canvas.clientHeight
    if (!width||!height) return
    camera.aspect=width/height
    camera.fov=camera.aspect<1 ? 72 : 54
    camera.updateProjectionMatrix()
    renderer.setPixelRatio(Math.min(1.65,devicePixelRatio))
    renderer.setSize(width,height,false)
  }
  function draw(race,mode) {
    const hero=race.runners[0], t=race.time
    const waiting=mode==='ready', won=mode==='finished'
    for (const [i,r] of race.runners.entries()) {
      const {base,pilot,legs,arms,ears,shadow}=actors[i]
      base.position.set(r.x,0,-r.s)
      const stride=Math.sin(t*14+i)*.82
      pilot.rotation.y=(!i && (waiting || won))?Math.PI-.27:-r.vx*.046
      pilot.rotation.z=-r.vx*.028
      pilot.position.y=r.y+(r.wait?0:Math.abs(stride)*.11)
      pilot.rotation.x=r.wait ? (1-r.wait/.64)*6.28 : 0
      shadow.visible=!r.wait
      for (const side of [0,1]) {
        const dir=side?1:-1
        legs[side].rotation.x=dir*stride
        arms[side].rotation.x=-dir*stride
        arms[side].rotation.z=dir*(won || r.y>0 ? 1.58:.27)
        ears[side].rotation.z=dir*(-.23+stride*.14)
      }
    }
    pillars.forEach((g,i)=>{ g.position.x=postX(posts[i],t) })
    rollers.forEach(g=>{g.rotation.x=t*4})
    const x=hero.x*.72, z=-hero.s
    const portrait=camera.aspect<1
    camera.position.set(x,won?2.4:portrait?4.7:4.05,z+(won?4.5:portrait?6.7:5.55))
    camera.lookAt(x*.9,won?1.24:.5,z-(won?0:portrait?4.75:5.65))
    renderer.render(scene,camera)
  }
  function dispose() {
    const geometries=new Set()
    scene.traverse(o=>{ if(o.geometry) geometries.add(o.geometry) })
    geometries.forEach(g=>g.dispose())
    materials.forEach(m=>m.dispose())
    renderer.dispose()
  }
  resize()
  return { draw, resize, dispose }
}
