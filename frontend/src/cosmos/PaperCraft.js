import * as T from 'three'
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'
import { group, mesh, halo } from './Stage.js'

// These parts share a hinge. Bake their local transforms into a pair of meshes
// so that each joint, gilded edge and lantern doesn't require another draw call.
function workshop(parent) {
  const bins = [[], []]
  function part(geometry, color, luminous = false) {
    const g = geometry.index ? geometry.toNonIndexed() : geometry
    if (g !== geometry) geometry.dispose()
    g.deleteAttribute('uv')
    const pigment = new T.Color(color)
    const colors = new Float32Array(g.attributes.position.count * 3)
    for (let i = 0; i < colors.length; i += 3) pigment.toArray(colors, i)
    g.setAttribute('color', new T.BufferAttribute(colors, 3))
    bins[+luminous].push(g)
  }
  function box(x,y,z,w,h,d,color,lit) {
    part(new T.BoxGeometry(w,h,d).translate(x,y,z),color,lit)
  }
  function beam(a,b,r,color) {
    const start = new T.Vector3(...a), end = new T.Vector3(...b)
    const direction = end.clone().sub(start)
    const mid = start.lerp(end,.5)
    const rot = new T.Quaternion().setFromUnitVectors(new T.Vector3(0,1,0),direction.clone().normalize())
    part(new T.CylinderGeometry(r,r,direction.length(),7).applyQuaternion(rot).translate(...mid),color)
  }
  function cut(shape,depth,z,color) {
    part(new T.ExtrudeGeometry(shape,{depth,bevelEnabled:false,curveSegments:12}).translate(0,0,z-depth/2),color)
  }
  function finish() {
    bins.forEach((parts,i)=>{
      if (!parts.length) return
      const Material = i ? T.MeshBasicMaterial : T.MeshLambertMaterial
      const piece = mesh(parent,mergeGeometries(parts),new Material({vertexColors:true}))
      piece.castShadow = piece.receiveShadow = !i
      parts.forEach(g=>g.dispose())
    })
  }
  return {part,box,beam,cut,finish}
}

const ink = 0x193e48, gold = 0xf1b34d, red = 0xa3281e, jade = 0x29706b

export function buildCrossing(parent) {
  const {cut,box,part,beam,finish} = workshop(parent)
  // Continuous extruded soffits. No billboard intersects either side of the deck.
  const body = new T.Shape()
  body.moveTo(-2.5,0)
  for (const x of [-1.58,0,1.58]) {
    body.lineTo(x-.665,0)
    body.bezierCurveTo(x-.65,.68,x+.65,.68,x+.665,0)
  }
  body.lineTo(2.5,0)
  body.lineTo(2.5,.61)
  body.lineTo(-2.5,.61)
  body.closePath()
  cut(body,1.12,0,0x997153)
  box(0,.624,0,5.08,.062,1.24,ink)
  box(0,.663,0,5.01,.025,1.06,0xc07a43)
  for(let i=-10;i<=10;i++) box(i*.232,.676,0,.014,.005,1.03,0x744538)
  for (const side of [-1,1]) {
    // Single stepped outline, including the landing, instead of overlapping boxes.
    const steps = new T.Shape()
    steps.moveTo(side*2.5,0)
    for (let i=0;i<5;i++) {
      const x=2.5+i*.17, h=.135*(5-i)
      steps.lineTo(side*x,h)
      steps.lineTo(side*(x+.17),h)
      box(side*(x+.156),h,0,.024,.009,1.11,gold)
    }
    steps.lineTo(side*3.35,0)
    steps.closePath()
    cut(steps,1.12,0,0xdcb883)
    const z=side*.556
    box(0,.602,side*.619,5,.024,.019,gold)
    for(const x of [-2.38,-.79,.79,2.38]) {
      box(x,.258,z,.175,.516,.12,ink)
      box(x,.075,z,.24,.14,.17,jade)
      box(x,.514,z,.238,.09,.18,0xe6b873)
    }
    for (const x of [-1.58,0,1.58]) {
      for(let i=0;i<15;i++){
        const a=Math.PI*(i+.035)/15, b=Math.PI*(i+.965)/15
        const wedge=new T.Shape()
        for(const [t,r,h] of [[a,.66,.505],[b,.66,.505],[b,.746,.58],[a,.746,.58]]){
          const px=x+r*Math.cos(t), py=h*Math.sin(t)
          if(t===a && r===.66) wedge.moveTo(px,py)
          else wedge.lineTo(px,py)
        }
        wedge.closePath()
        cut(wedge,.06,z,i===7?gold:i%2?0xffe4ad:0xe2c28c)
      }
    }
    // Painted balustrade follows a shallow bow, with separate brass coping.
    const crown = x => .99+.24*(1-(x/2.5)**2)
    const rail = new T.Shape()
    rail.moveTo(-2.5,crown(-2.5))
    rail.quadraticCurveTo(0,1.47,2.5,crown(2.5))
    rail.lineTo(2.5,.91)
    rail.quadraticCurveTo(0,1.39,-2.5,.91)
    rail.closePath()
    cut(rail,.11,z,red)
    box(0,.738,z,5,.074,.09,red)
    for(let i=0;i<=12;i++) {
      const x=(i-6)*5/12, h=crown(x)
      const major=i%3===0, r=major ? .096 : .055
      box(x,(.675+h)/2,z,r,h-.675,r,major?ink:red)
      if(major) {
        box(x,h+.02,z,.137,.068,.137,ink)
        part(new T.OctahedronGeometry(.085).translate(x,h+.102,z),gold)
      }
      if(i===12) continue
      const end=x+5/12
      beam([x,h,z],[end,crown(end),z],.021,gold)
      const mid=(x+end)/2, top=crown(mid)-.075
      beam([x,.76,z],[mid,top,z],.016,jade)
      beam([mid,top,z],[end,.76,z],.016,jade)
    }
  }
  finish()
}

function lantern(craft,x,y,z,s) {
  const {part,box}=craft
  part(new T.SphereGeometry(.145,8,5).scale(s,s*1.12,s).translate(x,y,z),0xe43e21,true)
  for(const side of [-1,1]) {
    box(x,y+side*.155*s,z,.16*s,.046*s,.16*s,gold)
    part(new T.TorusGeometry(.13*s,.009*s,3,9).rotateX(Math.PI/2).translate(x,y+side*.07*s,z),0xffbe59,true)
  }
  box(x,y-.265*s,z,.034*s,.18*s,.036*s,0xf29438,true)
}

export function buildQuays(parent,glow) {
  const craft=workshop(parent)
  for(const side of [-1,1]){
    const x=side*2.1
    for(let i=0;i<36;i++){
      const z=(i-17.5)*.38
      if(Math.abs(z+2.1)<.69 || Math.abs(z-2.65)<.69) continue
      craft.box(x,.062,z,.23,.124,.37,i%2?0xc6ad8a:0xd5bb97)
      if(i%3===0) {
        craft.box(x,.18,z,.13,.36,.13,jade)
        craft.box(x,.36,z,.17,.05,.17,gold)
      }
    }
    // All six street lamps on each bank share the quay geometry.
    for(const z of [-5.8,-2.8,-1.4,1.95,3.38,5.9]){
      const x=side*2.53
      craft.beam([x,0,z],[x,1.38,z],.042,ink)
      craft.part(new T.CylinderGeometry(.065,.14,.3,8).translate(x,.15,z),0x9b6742)
      craft.box(x,1.48,z,.24,.38,.24,0xffce65,true)
      craft.part(new T.ConeGeometry(.235,.18,4).rotateY(.78).translate(x,1.76,z),ink)
      for(const dx of [-.12,.12])craft.beam([x+dx,1.26,z+.12],[x+dx,1.68,z+.12],.018,ink)
      halo(parent,glow,x,1.48,z+.17,1.04)
    }
    // Suspended lights sit above the side streets, clear of the delivery route.
    for(const z of [-3.52,3.58]){
      const cord = t=>[side*(3.68+t*5.7),2.09-1.7*t*(1-t),z+.28*Math.sin(t*Math.PI)]
      for(const t of [0,1]) {
        const [px,py,pz]=cord(t)
        craft.beam([px,0,pz],[px,py+.12,pz],.045,ink)
        craft.box(px,py+.12,pz,.14,.095,.14,gold)
      }
      for(let i=0;i<8;i++){
        craft.beam(cord(i/8),cord((i+1)/8),.018,ink)
        const [px,py,pz]=cord((i+.5)/8)
        lantern(craft,px,py-.16,pz,i%2 ? .8 : 1)
        if(i%2===0) halo(parent,glow,px,py-.14,pz+.12,.78)
      }
    }
  }
  craft.finish()
}

// Folded lotus lights share two draw calls. Keep a clear channel for the boats.
export function riverLights(parent,glow) {
  const raft=group(parent)
  const craft=workshop(raft)
  for(const [x,z] of [[1.18,4.6],[.7,5.24],[1.36,5.88],[-1.38,3.72],
    [-1.1,.28],[-.63,-.5],[1.53,1.28],[.86,-4.1],[1.38,-5.15]]) {
    craft.part(new T.CylinderGeometry(.113,.067,.156,6).translate(x,.106,z),0xffcf62,true)
    for(let i=0;i<6;i++){
      const a=i*Math.PI/3
      const petal=new T.OctahedronGeometry(1).scale(.085,.022,.123)
      petal.rotateX(-.46).translate(0,.067,.104).rotateY(a).translate(x,0,z)
      craft.part(petal,i%2 ? 0xfe957c : 0xdf5845)
    }
    halo(raft,glow,x,.18,z,.62)
  }
  craft.finish()
  return raft
}

export function ferry(parent,glow,x,z,heading) {
  const boat=group(parent,x,.03,z)
  boat.rotation.y=heading
  const craft=workshop(boat)
  const hull=new T.Shape()
  hull.moveTo(-.96,.31)
  hull.quadraticCurveTo(0,.09,.96,.31)
  hull.lineTo(.59,0)
  hull.lineTo(-.58,0)
  hull.closePath()
  craft.cut(hull,.45,0,0x66372b)
  craft.box(-.08,.25,0,1.13,.11,.43,0xc6864d)
  craft.box(-.12,.405,0,.76,.27,.39,0xffcc70,true)
  for(const d of [-1,1]){
    for(let i=-2;i<=2;i++)craft.box(-.12+i*.19,.405,d*.206,.037,.29,.045,ink)
    craft.box(-.12,.53,d*.19,.95,.055,.16,red)
  }
  craft.part(new T.CylinderGeometry(.268,.268,.94,12,1,false,0,Math.PI)
    .rotateZ(Math.PI/2).translate(-.12,.54,0),ink)
  for(let i=-2;i<=2;i++){
    craft.part(new T.TorusGeometry(.269,.012,5,14,Math.PI)
      .rotateY(Math.PI/2).translate(-.12+i*.22,.54,0),0xcf9455)
  }
  craft.box(.354,.6,0,.02,.11,.21,0xffbd58,true)
  craft.box(.369,.6,0,.018,.13,.018,ink)
  craft.beam([-.63,.31,-.18],[-.15,.047,-.69],.021,0xc17c37)
  craft.beam([-.15,.047,-.69],[-.04,.024,-.79],.042,0x784830)
  craft.beam([.53,.16,0],[.53,.82,0],.021,ink)
  lantern(craft,.53,.67,0,.64)
  craft.finish()
  halo(boat,glow,.46,.54,.14,.92)
  return boat
}
