import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'
import * as T from 'three'
import { halo, texture } from './Stage'

// Build all rigid details in local coordinates. A rotating habitat is a single
// parent with a handful of draw calls, even with thousands of lit windows.
export function orbitalParts(parent,materials){
  const bins=new Map()
  let seed=1871
  const random=()=>((seed=seed*16807%2147483647)/2147483647)
  const matrix=new T.Matrix4(),q=new T.Quaternion(),v=new T.Vector3()
  const up=new T.Vector3(0,1,0)
  function add(material,kind){
    if(!bins.has(material))bins.set(material,[[],[]])
    bins.get(material)[kind].push(matrix.clone())
  }
  function box(mat,x,y,z,w,h,d,angle=0,roll=0){
    matrix.makeRotationX(angle)
    if(roll)matrix.multiply(new T.Matrix4().makeRotationZ(roll))
    matrix.scale(v.set(w,h,d)).setPosition(x,y,z)
    add(mat,0)
  }
  function pipe(mat,a,b,r){
    const start=new T.Vector3(...a),end=new T.Vector3(...b)
    const mid=new T.Vector3().lerpVectors(start,end,.5)
    const length=start.distanceTo(end)
    q.setFromUnitVectors(up,end.sub(start).normalize())
    matrix.compose(mid,q,v.set(r,length,r))
    add(mat,1)
  }
  function radial(mat,x,r,a,w,h,d,roll=0){
    box(mat,x,r*Math.cos(a),r*Math.sin(a),w,h,d,a,roll)
  }
  function finish(){
    for(const [mat,kinds] of bins){
      kinds.forEach((list,index)=>{
        if(!list.length)return
        const geo=index?new T.CylinderGeometry(1,1,1,8):new T.BoxGeometry()
        // Software drivers can emulate every instance with a separate draw.
        if(materials.compact){
          const parts=list.map(matrix=>geo.clone().applyMatrix4(matrix))
          parent.add(new T.Mesh(mergeGeometries(parts),mat))
          for(const part of parts)part.dispose()
          geo.dispose()
          return
        }
        const batch=new T.InstancedMesh(geo,mat,list.length)
        list.forEach((m,i)=>batch.setMatrixAt(i,m))
        batch.receiveShadow=!!mat.isMeshPhongMaterial
        batch.castShadow=batch.receiveShadow && list.length<450
        parent.add(batch)
      })
    }
    bins.clear()
  }
  return {...materials,box,pipe,radial,finish,random}
}
export function signalLights(){
  const map=texture(96,96,ctx=>{
    const grad=ctx.createRadialGradient(48,48,0,48,48,48)
    for(const [t,c] of [[0,'#fff'],[.09,'#ffffffc9'],[.25,'#ffffff47'],[1,'#ffffff00']])grad.addColorStop(t,c)
    ctx.fillStyle=grad
    ctx.fillRect(0,0,96,96)
  })
  function flare(color){
    return new T.SpriteMaterial({color,map,transparent:true,depthWrite:false,blending:T.AdditiveBlending})
  }
  const amber=flare(0xff9425),blue=flare(0x12beff),red=flare(0xff2b08)
  function lamp(target,mat,x,r,a,size){
    return halo(target,mat,x,r*Math.cos(a),r*Math.sin(a),size)
  }
  return {amber,blue,red,lamp}
}
