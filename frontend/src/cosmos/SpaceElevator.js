import * as T from 'three'
import { group } from './Stage'
import { shipyard } from './Shipyard'
import { orbitalParts, signalLights } from './OrbitalParts'

const tau=2*Math.PI

// The service axis is local +X, rotated upright at the end. Both cars and
// their running gear are children of the same guideway, including on close-up.
export function spaceElevator(scene,map,compact){
  const terminal=group(scene)
  const kit=shipyard(terminal,1.7,map,compact)
  const {drum,black,steel,frost,navy,red,grey,ion,warm,light}=kit
  const {box,pipe,radial,finish}=orbitalParts(terminal,kit)
  const {lamp,red:stop,blue,amber}=signalLights()
  // Twin lift tracks and separate tension members.
  for(const s of [-1,1]){
    for(const k of [-1,1]){
      pipe(steel,[-10,.535*s+.226*k,-.14],[7,.535*s+.226*k,-.14],.031)
      pipe(grey,[-10,.535*s+.226*k,.13],[7,.535*s+.226*k,.13],.021)
      pipe(black,[-10,s*.993,.23*k],[2.248,s*.993,.23*k],.04)
      pipe(steel,[-10,s*1.082,.224*k],[2.248,s*1.082,.224*k],.013)
      pipe(steel,[-7.18,.99*s,.23*k],[-5.48,1.29*s,.39*k],.04)
      pipe(grey,[-5.48,1.29*s,.39*k],[-4.13,.99*s,.23*k],.04)
    }
    for(let j=0;j<35;j++){
      box(j%4?steel:warm,j*.247-6.91,.988*s,0,.035,.071,.502)
      box(grey,j*.247-6.91,.535*s,0,.034,.534,.048)
    }
    box(black,-1.31,.143*s,0,14.84,.106,.169)
    box(ion,-1.31,.143*s,.091,14.84,.02,.018)
  }
  // Transfer hub, berthing collars and spoke trusses.
  for(const [x,w,r,mat] of [[1.94,.282,1.23,navy],[2.134,.118,1.33,red],[2.441,.47,1.154,steel],
    [2.717,.109,1.376,grey],[3.087,.694,.894,frost],[3.471,.124,1.078,navy],
    [3.556,.049,1.054,ion],[3.71,.238,.972,steel],[4,.31,.754,frost],[4.284,.2,.55,red],[4.521,.36,.408,navy]]){
    drum(mat,x,0,0,w,r)
  }
  for(let i=0;i<40;i++){
    const a=i*tau/40
    radial(navy,2.563,2.326,a,.431,.321,.38)
    radial(i%10===1?red:frost,2.699,2.47,a,.213,.214,.38)
    radial(grey,2.367,2.48,a,.105,.14,.362)
    for(let j=-1;j<=1;j++)radial(i%3?warm:light,2.506,2.499,a+j*.044,.048,.02,.079)
    radial(steel,3.025,.933,a,.476,.09,.109)
    radial(warm,3.258,.982,a,.034,.027,.092)
    if(i%5)continue
    radial(steel,2.5,1.764,a,.18,1.349,.195)
    radial(grey,3.014,1.621,a,.054,1.723,.082,-.587)
    radial(steel,2.059,1.752,a,.057,1.351,.105,.431)
    radial(black,2.469,2.573,a,.603,.177,.285)
    lamp(terminal,amber,2.63,2.728,a,.534)
    radial(grey,4.62,.357,a,.92,.097,.063)
    lamp(terminal,stop,5.091,.356,a,.263)
    radial(i%2?navy:grey,1.902,1.157,a,.872,.202,.26)
    lamp(terminal,blue,1.509,1.18,a,.467)
  }
  for(const s of [-1,1]){
    box(steel,3.647,s*1.731,0,.083,2.466,.097)
    for(let i=0;i<4;i++){
      const y=s*(1.372+.361*i)
      box(navy,3.751,y,0,.712,.344,.066)
      for(let j=0;j<6;j++)box(grey,3.452+.121*j,y,.041,.012,.342,.015)
      box(steel,3.75,y,.049,.71,.012,.021)
    }
    pipe(steel,[4.38,s*.541,0],[3.58,s*2.85,0],.019)
  }
  finish()
  kit.finish()
  const cars=[-1,1].map((s,i)=>{
    const car=group(terminal,0,.535*s,.239)
    const {radial,box,finish}=orbitalParts(car,kit)
    box(navy,0,0,0,1.69,.591,.63)
    box(i?frost:red,.428,0,0,.708,.63,.638)
    box(frost,-.405,0,0,.615,.657,.652)
    for(let n=0;n<4;n++){
      const a=n*tau/4
      radial(steel,0,.409,a+Math.PI/4,1.93,.097,.106)
      radial(black,.555,.33,a,.226,.067,.49)
      for(let j=0;j<5;j++){
        radial(j%2?warm:light,.584,.371,a+(j-2)*.206,.062,.022,.042)
        radial(steel,-.613+j*.108,.332,a,.071,.048,.429)
      }
      radial(grey,.873,.201,a,.283,.171,.31,-.43)
      radial(navy,-.837,.237,a,.212,.156,.299)
      radial(ion,-.933,.234,a,.037,.089,.205)
      lamp(car,blue,-.97,.246,a,.421)
    }
    finish()
    return car
  })
  return (camera,amount,clock,yaw,zoom)=>{
    terminal.visible=amount>.001
    if(!terminal.visible)return
    const extent=camera.position.z*Math.tan(camera.fov*Math.PI/360)
    const scale=extent/6.29*Math.min(1,camera.aspect/.96)
    terminal.scale.setScalar(scale/zoom)
    terminal.position.x=extent*camera.aspect*(-1.72+1.308*amount)
    terminal.rotation.set(.128,0,Math.PI/2+.118,'ZXY')
    terminal.rotateX(yaw+.19)
    stop.opacity=.55+.45*Math.sin(clock*3.33)
    const travel=.5-.5*Math.cos(clock*.53+1.28)
    cars[0].position.x=-5.23+6.08*travel
    cars[1].position.x=.85-6.08*travel
  }
}
