import * as T from 'three'
import { mergeGeometries } from 'three/addons/utils/BufferGeometryUtils.js'
import { group, mesh, texture, halo } from './Stage'

// A sequence of bevelled cross sections along the thrust axis.
// Each station gives x, half height, half beam and the two centre offsets.
function shell(stations, bevel=.36) {
  const vertices=[], uv=[]
  const sections=stations.map(([x,h,w,y=0,z=0])=>{
    const b=Math.min(h,w)*bevel
    return [[h,b-w],[h,w-b],[h-b,w],[b-h,w],[-h,w-b],[-h,b-w],[b-h,-w],[h-b,-w]]
      .map(([dy,dz])=>[x,y+dy,z+dz])
  })
  function face(a,b,c,d,axis){
    for(const p of [a,b,c,c,d,a]){
      vertices.push(...p)
      uv.push((axis===2?p[2]:p[0])*.59,(axis===0?p[2]:p[1])*.59)
    }
  }
  for(let i=1;i<sections.length;i++){
    const l=sections[i-1], r=sections[i]
    for(let j=0;j<8;j++){
      const k=(j+1)%8
      face(l[j],l[k],r[k],r[j],j%4===0?0:1)
    }
  }
  for(const ring of [sections[0],sections.at(-1).slice().reverse()]){
    for(let i=1;i<=3;i++)face(ring[0],ring[i*2-1],ring[i*2],ring[(i*2+1)%8],2)
  }
  const geo=new T.BufferGeometry()
  geo.setAttribute('position',new T.Float32BufferAttribute(vertices,3))
  geo.setAttribute('uv',new T.Float32BufferAttribute(uv,2))
  geo.computeVertexNormals()
  return geo
}

export function shipyard(ship,scale,map,compact=false){
  map.wrapS=map.wrapT=T.RepeatWrapping
  map.colorSpace=T.SRGBColorSpace
  map.anisotropy=compact ? 1 : 2
  const alloy=(color,shine=24)=>compact ? new T.MeshLambertMaterial({color,map}) : new T.MeshPhongMaterial({color,map,shininess:shine,specular:0x52687c})
  const frost=alloy(0xe6f2ff), grey=alloy(0x8198b0), navy=alloy(0x263951)
  const black=alloy(0x0e1929,9), red=alloy(0xff491d), steel=alloy(0x526375)
  const lamp=color=>new T.MeshBasicMaterial({color})
  const light=lamp(0xb7ffff), ion=lamp(0x22c8ff), warm=lamp(0xffbb52), signal=lamp(0xff481a)
  const bins=new Map()
  const geometry=(mat,geo)=>{
    if(!bins.has(mat))bins.set(mat,[])
    bins.get(mat).push(geo)
  }
  const plate=(mat,sections,b)=>geometry(mat,shell(sections,b))
  function block(mat,x,y,z,length,h,w,roll=0,bank=0){
    const geo=new T.BoxGeometry(length,h,w).toNonIndexed()
    geo.rotateZ(roll).rotateX(bank).translate(x,y,z)
    geometry(mat,geo)
  }
  function drum(mat,x,y,z,length,r1,r2=r1){
    const geo=new T.CylinderGeometry(r2,r1,length,compact ? 12 : 32).toNonIndexed()
    geometry(mat,geo.rotateZ(-Math.PI/2).translate(x,y,z))
  }

  const engines=[]
  function engine(x,y,z,r){
    engines.push({x,y,z,r})
    if(compact){
      drum(steel,x+.88*r,y,z,1.76*r,r,r*.85)
      drum(red,x+.28*r,y,z,.12*r,r*1.05)
      drum(ion,x-.04*r,y,z,.12*r,r*.78)
      drum(light,x-.12*r,y,z,.05*r,r*.56)
      return
    }
    drum(black,x+.9*r,y,z,1.84*r,r*.95,r*.85)
    for(const [offset,width,size,mat] of [[.12,.22,1,steel],[.23,.04,.99,light],[.36,.19,1.06,navy],[.49,.06,1,ion],[.82,.56,1.04,grey],[1.19,.084,1,red],[1.46,.42,1.12,frost]]){
      drum(mat,x+offset*r,y,z,width*r,size*r)
    }
    for(let j=0;j<20;j++){
      const a=j*Math.PI/10
      block(navy,x+.58*r,y+1.045*r*Math.cos(a),z+1.045*r*Math.sin(a),.96*r,.07*r,.122*r,0,a)
    }
    drum(navy,x,y,z,.07*r,.94*r)
    drum(ion,x-.049*r,y,z,.04*r,.84*r)
    drum(black,x-.076*r,y,z,.03*r,.72*r)
    drum(light,x-.101*r,y,z,.035*r,.62*r)
  }
  function finish(){
    for(const [mat,parts] of bins){
      const geo=mergeGeometries(parts)
      if(scale!==1){
        const uv=geo.attributes.uv
        for(let i=0;i<uv.count;i++)uv.setXY(i,uv.getX(i)*scale,uv.getY(i)*scale)
      }
      const body=mesh(ship,geo,mat)
      body.castShadow=body.receiveShadow=!!mat.isMeshPhongMaterial
      parts.forEach(g=>g.dispose())
    }
    return engines
  }
  return {compact,frost,grey,navy,black,red,steel,light,ion,warm,signal,alloy,plate,block,drum,engine,finish}
}

export function escort(ship,map,compact){
  const {frost,grey,navy,black,red,steel,light,ion,warm,signal,plate,block,drum,engine,finish}=shipyard(ship,1,map,compact)
  // At fleet scale the escorts occupy only a few dozen pixels.
  if(compact){
    plate(grey,[[-4.6,.61,1.29],[-2,.92,1.6],[2,.48,.83],[5.85,.05,.14]])
    plate(frost,[[-3,.18,.8,.7],[-1,.27,.67,1],[1,.1,.49,.64]])
    for(const side of [-1,1]){
      plate(navy,[[-4,.13,1,0,2*side],[.2,.23,.84,0,1.68*side],[3,.05,.12,0,side]])
      block(red,-2.5,.28,2*side,.44,.1,1.42)
      drum(ion,-4.36,0,1.73*side,.6,.46)
    }
    return finish()
  }
  // Recessed centre spine, pressure hull and ventral keel.
  plate(black,[[-4.68,.46,1.06],[-3.34,.85,1.35],[-.65,.72,1.26],[2.8,.41,.86],[4.1,.22,.62]])
  plate(grey,[[-4.37,.18,.9,-.52],[-3,.42,1.25,-.6],[-.4,.36,1.21,-.54],[2.95,.12,.74,-.37],[3.9,.08,.62,-.29]])
  plate(navy,[[-3.54,.13,.48,-.96],[-1.5,.24,.59,-1],[1.3,.06,.38,-.63]])
  plate(frost,[[-3.95,.25,1,.46],[-2.65,.44,1.35,.63],[-.25,.31,1.15,.56],[2.3,.16,.8,.36],[3.48,.08,.66,.27]])
  plate(navy,[[-3.9,.16,.38,.79],[-2.38,.21,.53,1.04],[-.13,.21,.49,.88],[2.6,.04,.22,.48]])
  plate(grey,[[-3.45,.13,.29,1.1],[-2.15,.14,.4,1.22],[.1,.11,.37,.99],[1.88,.04,.2,.66]])
  // The terraced command citadel has a continuous glass slit between armour lips.
  plate(steel,[[-2.88,.2,.31,1.27],[-2.05,.38,.43,1.38],[-1.13,.23,.47,1.27],[-.56,.08,.3,1.2]])
  plate(navy,[[-2.56,.15,.54,1.61],[-1.94,.16,.68,1.68],[-1.14,.1,.47,1.59]])
  plate(ion,[[-2.53,.035,.55,1.62],[-1.94,.044,.7,1.71],[-1.125,.047,.47,1.6]])
  plate(frost,[[-2.68,.054,.55,1.73],[-1.98,.11,.71,1.81],[-1.08,.052,.47,1.71]])
  for(let i=0;i<7;i++){
    block(navy,-2.3+i*.115,1.94,i*.052-.156,.028,.26+(i%3)*.11,.028,-.32)
  }
  for(let j=0;j<14;j++){
    block(steel, .3+j*.133,.982-j*.024,0,.062,.045,.35,-.18)
  }
  for(const s of [-1,1]){
    function flank(mat,sections,b){
      plate(mat,sections.map(([x,h,w,y,z])=>[x,h,w,y,z*s]),b)
    }
    engine(-4.94,.01,s*.58,.534)
    engine(-4.48,.085,s*2.03,.668)
    engine(-3.51,-.39,s*2.8,.29)
    // Lateral hangars between the central hull and the armoured propulsion pods.
    flank(steel,[[-3.64,.38,.9,0,1.61],[-1.12,.46,1.04,-.13,1.56],[1.76,.2,.46,-.14,1.14]])
    flank(black,[[-3.79,.66,.7,.06,2.02],[-2.11,.68,.78,.05,2.02],[.34,.38,.56,-.04,1.86],[1.37,.19,.27,-.08,1.61]])
    flank(frost,[[-3.84,.24,.65,.52,2.03],[-2.65,.36,.81,.56,2.05],[-1.6,.33,.8,.54,2.04],[.36,.2,.55,.21,1.86],[1.74,.058,.26,.07,1.52]])
    flank(navy,[[-3.8,.23,.63,-.42,2],[-2.5,.29,.77,-.48,2.06],[.37,.16,.52,-.32,1.82],[1.62,.06,.24,-.18,1.56]])
    flank(red,[[-3.75,.04,.17,.76,2.32],[-2.64,.05,.18,.92,2.4],[-1.57,.048,.17,.87,2.39],[.67,.024,.06,.38,2.07]])
    for(let i=0;i<11;i++){
      block(steel,-3.45+i*.112,.88+i*.012,s*1.84,.069,.091,.43,.08)
      block(i%3?light:warm,-3.55+i*.116,.146,s*2.797,.082,.029,.02)
    }
    block(black,-1.73,-.015,2.76*s,1.24,.46,.12)
    for(const h of [-.202,.202])block(ion,-1.74,h,2.83*s,1.26,.024,.018)
    for(let i=0;i<15;i++)block(i%4?steel:warm,-2.3+i*.081,0,2.83*s,.016,.328,.015)
    // Swept heat radiators and canted split stabilisers.
    flank(navy,[[-4.64,.03,.16,-.13,3.94],[-3.17,.12,.89,-.08,3.09],[-.61,.1,.44,-.1,2.48],[.44,.024,.18,-.09,2.28]])
    flank(grey,[[-4.37,.028,.11,-.02,3.94],[-2.78,.074,.63,.02,3.11],[-1.17,.04,.36,.05,2.64]])
    flank(red,[[-4.74,.02,.07,-.1,4.03],[-3.23,.043,.12,.02,3.92],[-1.17,.02,.052,.05,2.93]])
    flank(frost,[[-4.7,.045,.052,1.94,2.7],[-4.04,.61,.092,1.31,2.48],[-3.21,.59,.132,.99,2.33],[-1.27,.06,.16,.7,2.17]])
    flank(navy,[[-4.71,.039,.054,1.96,2.7],[-4.11,.2,.149,1.74,2.6],[-3.19,.05,.155,1.46,2.43]])
    flank(red,[[-4.4,.06,.083,1.7,2.63],[-3.75,.1,.155,1.47,2.5],[-2.3,.024,.15,1.02,2.29]])
    flank(steel,[[-4.07,.04,.035,-1.51,2.81],[-3.28,.41,.079,-.98,2.56],[-1.75,.04,.12,-.54,2.23]])
    block(signal,-4.63,1.977,s*2.705,.11,.046,.12)
    // Paired bow spars frame an open launch channel.
    flank(black,[[-.7,.54,.64,.02,1.05],[1.5,.52,.59,0,1.06],[4.65,.32,.45,-.06,.75],[5.79,.23,.292,-.11,.64]])
    flank(frost,[[-.76,.28,.64,.49,1.04],[.55,.28,.638,.44,1.082],[3.21,.203,.54,.31,.91],[4.87,.164,.46,.198,.752],[5.92,.07,.28,.077,.64]])
    flank(grey,[[-.79,.24,.65,-.45,1.06],[1.34,.215,.62,-.43,1.06],[4.93,.113,.45,-.32,.737],[5.81,.06,.29,-.265,.64]])
    flank(navy,[[.3,.076,.28,.713,1.09],[1.7,.097,.31,.652,1.046],[4.76,.055,.19,.355,.73],[5.68,.04,.121,.183,.63]])
    flank(red,[[1.67,.055,.1,.731,1.214],[4.77,.042,.09,.395,.82],[5.82,.02,.049,.174,.723]])
    flank(steel,[[.65,.236,.2,.04,1.67],[2.49,.269,.246,-.02,1.58],[3.68,.165,.2,-.05,1.409],[4.13,.05,.08,-.03,1.27]])
    flank(frost,[[.84,.083,.122,.241,1.715],[2.36,.103,.236,.218,1.583],[4.25,.04,.12,.034,1.254]])
    flank(ion,[[.9,.022,.019,.021,1.866],[2.49,.022,.019,.012,1.83],[3.65,.021,.016,-.025,1.61]])
    flank(light,[[3.95,.029,.035,-.02,1.322],[4.9,.027,.035,-.07,1.174],[5.72,.023,.032,-.092,.944]])
    for(let j=0;j<3;j++){
      block(j===2?red:frost,2.3+.16*j,.731-.015*j,s*1.041,.084,.031,.427,-.1)
      block(j===1?light:ion,5.802,-.158+j*.08,s*.634,.05,.026,.41)
      block(steel,5.455,-.102+j*.078,s*.45,.994,.026,.042)
    }
    for(let j=0;j<21;j++){
      block(j%4===0?warm:light,-1.45+j*.088,1.022-j*.004,s*.505,.051,.025,.022)
      block(j%3===0?steel:light,-1.39+j*.084,.966-j*.004,s*.504,.048,.02,.021)
      block(j%5===0?warm:light,.843+j*.113,.095-j*.005,s*.509,.075,.024,.023)
      block(j%4===0?grey:black,.516+j*.134,.412-j*.029,s*1.576,.055,.092,.135,-.185)
    }
    for(let j=0;j<8;j++){
      block(steel,.04+j*.11,.779-j*.007,s*1.096,.058,.082,.33,-.052)
      block(navy,4.32+j*.079,.139-j*.009,s*(1.267-j*.012),.036,.22,.039,-.42)
    }
    // Narrow sensor rails along the outer edge.
    flank(navy,[[-2.43,.056,.09,.01,3.2],[-1.66,.12,.127,.015,3.12],[.72,.026,.047,.051,2.82]])
    flank(ion,[[-1.75,.021,.02,.04,3.244],[.72,.014,.02,.052,2.871]])
    drum(steel,5.414,-.085,s*.327,1.807,.058,.027)
    drum(light,6.32,-.085,s*.327,.067,.023)
  }
  block(ion,4.125,.015,0,.06,.15,.702)
  block(light,4.16,.015,0,.012,.064,.64)
  return finish()
}

export function propulsion(ship,engines){
  const flare=texture(128,128,ctx=>{
    const g=ctx.createRadialGradient(64,64,0,64,64,64)
    for(const [p,c] of [[0,'#ffffff'],[.14,'#acffff'],[.31,'#16ccffcb'],[.55,'#008cff77'],[1,'#0044ff00']])g.addColorStop(p,c)
    ctx.fillStyle=g
    ctx.fillRect(0,0,128,128)
  })
  const glow=new T.SpriteMaterial({map:flare,blending:T.AdditiveBlending,transparent:true,depthWrite:false})
  const beam=new T.ShaderMaterial({
    side:T.DoubleSide,forceSinglePass:true,blending:T.AdditiveBlending,transparent:true,depthWrite:false,
    vertexShader:`varying vec2 tex;
      varying float edge;
      void main(){
        tex=uv;
        vec4 v=modelViewMatrix*vec4(position,1.);
        edge=dot(normalize(normalMatrix*normal),normalize(-v.xyz));
        gl_Position=projectionMatrix*v;
      }`,
    fragmentShader:`varying vec2 tex;
      varying float edge;
      void main(){
        float f=pow(tex.y,2.65);
        float rays=.7+.3*pow(abs(sin(tex.x*94.248)),6.);
        gl_FragColor=vec4(mix(vec3(.02,.24,1.),vec3(.46,1.,1.),f*f),f*rays*smoothstep(.04,.68,abs(edge)));
        #include <colorspace_fragment>
      }`
  })
  const jets=engines.map(({x,y,z,r})=>{
    const plume=group(ship,x-.09*r,y,z)
    const jet=mesh(plume,new T.CylinderGeometry(r*.81,r*.14,r*6,32,1,true),beam,-3*r)
    jet.rotation.z=-Math.PI/2
    const spark=halo(ship,glow,x-.35*r,y,z,r*5)
    const streak=halo(ship,glow,x-.38*r,y,z,r)
    streak.scale.set(r*6,r*.15,1)
    return {plume,spark,r}
  })
  const light=new T.PointLight(0x16bfff,6,5)
  light.position.set(-8.2,0,0)
  ship.add(light)
  return (t,power)=>{
    jets.forEach(({plume,spark,r},i)=>{
      const pulse=.045*Math.sin(t*17+i)
      plume.scale.x=.79+pulse+power*2.5
      spark.scale.setScalar(r*(3.45+pulse+power*1.22))
    })
    light.intensity=6+power*7
  }
}
