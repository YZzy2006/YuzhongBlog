import { group } from './Stage'
import { shipyard, propulsion } from './Shipyard'
import { orbitalParts, signalLights } from './OrbitalParts'

const tau=2*Math.PI
const polar=(x,r,a)=>[x,r*Math.cos(a),r*Math.sin(a)]

// An inhabited wheel rotates independently of its central docking axle.
function habitat(frame,kit,lights,x,radius,width,phase){
  const rotor=group(frame,x)
  const {radial,pipe,finish,random,black,navy,steel,frost,grey,brass,red,warm,ion,light}=orbitalParts(rotor,kit)
  const {amber,blue,lamp}=lights
  const count=56,step=tau/count,span=radius*step
  for(let i=0;i<count;i++){
    const a=i*step, stripe=i%14===1||i%14===2
    const surface=stripe?red:(i%7===6?grey:frost)
    // A dark service channel between two pressure shells, lined in warm windows.
    if(kit.compact){
      radial(surface,0,radius,a,width,.66,span*.985)
      radial(i%3?warm:ion,0,radius+.34,a,.09,.024,span*.78)
      if(i%7===0){
        radial(steel,0,(radius+.4)*.5,a,.26,radius-1.1,.26)
        radial(navy,0,radius+.39,a,width*1.21,.238,span*.83)
        lamp(rotor,amber,width*.67,radius+.36,a,.77)
      }
      continue
    }
    radial(black,0,radius,a,width,.55,span*1.036)
    for(let s of [-1,1]){
      radial(surface,s*width*.36,radius+.051,a,width*.323,.672,span*.978)
      radial(steel,s*width*.535,radius+.026,a,.069,.59,span*.963)
      radial(navy,s*width*.578,radius+.026,a,.064,.31,span*1.01)
      radial(i%7?frost:brass,s*width*.611,radius+.253,a,.065,.148,span*.98)
      for(let j=-2;j<=2;j++){
        const ang=a+j*step*.183
        if(random()>.19)radial(random()<.6?warm:light,s*width*.61+.042*s,radius+.07,ang,.031,.053,.06)
        if(random()>.29)radial(warm,s*width*.61+.042*s,radius-.042,ang,.031,.044,.061)
      }
    }
    radial(steel,0,radius+.266,a,width*.327,.063,span*.723)
    radial(i%7===0?light:warm,0,radius+.306,a,.057,.023,span*.76)
    radial(black,0,radius-.337,a,width*.924,.166,span*.9)
    radial(i%4===0?warm:ion,0,radius-.423,a,width*.154,.026,span*.859)
    if(i%7===0){
      radial(navy,0,radius+.39,a,width*1.21,.238,span*.83)
      radial(brass,0,radius+.519,a,width*.919,.065,span*.38)
      lamp(rotor,amber,width*.67,radius+.36,a,.77)
      for(const s of [-1,1]){
        const from=polar(-s*.106,.954,a)
        pipe(steel,from,polar(s*width*.349,radius-.23,a+.096*s),.079)
        pipe(frost,polar(s*.08,1.02,a),polar(s*width*.4,radius-.278,a),.098)
        radial(grey,0,radius-.599,a,.624,.57,.59)
        radial(navy,0,radius-.894,a,.469,.18,.421)
      }
      radial(steel,0,(radius+.4)*.5,a,.23,radius-1.2,.23)
      radial(ion,.122,(radius+.36)*.5,a,.034,radius-1.5,.038)
      lamp(rotor,blue,.257,radius-.95,a,.695)
    }else if(i%2===1){
      radial(grey,-.069,radius+.41,a,width*.624,.083,.155)
    }
  }
  finish()
  return (time,speed)=>{rotor.rotation.x=phase+time*speed}
}

export function mothership(ship,map,compact){
  const kit=shipyard(ship,1.47,map,compact)
  const {drum,engine,alloy,black,steel,navy,grey,frost,red,ion,light,warm}=kit
  const brass=kit.brass=alloy(0xffac48)
  const {radial,pipe,random,finish}=orbitalParts(ship,kit)
  const signals=signalLights(),{amber,blue,lamp}=signals
  const rear=habitat(ship,kit,signals,-3.41,4.97,1.19,0)
  const forward=habitat(ship,kit,signals,-1.25,4.44,.84,.39)
  const approach=[]
  // Axial reactor, drive manifold and stationary bearings.
  drum(black,-.07,0,0,17.74,.92,.684)
  for(const [x,r,w,skin] of [
    [-8.1,1.61,.88,steel],[-7.17,1.88,1.25,grey],[-6.46,1.77,.138,red],
    [-5.85,1.5,.91,navy],[-4.76,1.22,1.09,steel],[-3.4,1.52,1.17,grey],
    [-2.38,1.247,.72,navy],[-1.26,1.396,1.18,steel],[-.48,1.23,.31,frost],
    [.26,1.46,.83,navy],[1.27,1.38,1.24,steel],[2.034,1.48,.141,red],
    [2.48,1.37,.49,frost],[3.28,1.13,.95,black],[4.354,1.38,1.196,steel],
    [5.13,1.633,.49,navy],[6.14,1.531,1.464,grey],[7.125,1.39,.513,black],
    [7.47,1.32,.24,brass],[8.024,1.125,.848,frost],[8.57,.912,.236,navy]
  ]){
    drum(skin,x,0,0,w,r)
    drum(black,x+w/2,0,0,.049,r+.012)
  }
  for(const [x,r] of [[-6.294,1.58],[-4.06,1.37],[-2.748,1.3],[-.634,1.414],[2.202,1.419],[5.48,1.569],[7.23,1.401],[8.482,1.039]]){
    drum(ion,x,0,0,.047,r)
  }

  engine(-9.611,0,0,1.06)
  for(let i=0;i<8;i++){
    const a=i*tau/8+tau/16
    const mount=polar(-9.15,1.557,a)
    engine(...mount,.469)
    radial(steel,-6.78,1.71,a,3.092,.497,.569)
    radial(i%2?frost:grey,-6.91,1.99,a,2.192,.185,.59)
    for(let j=0;j<6;j++)radial(navy,-7.73+.26*j,2.093,a,.159,.109,.42)
    if(i%2===0){
      // Four independent boosters are carried by splayed trusses.
      engine(...polar(-8.19,3.079,a),.708)
      for(const s of [-1,1]){
        pipe(steel,polar(-7.96,1.65,a+.17*s),polar(-6.67,3.027,a+.13*s),.129)
        pipe(grey,polar(-5.53,1.458,a+.181*s),polar(-6.054,3.089,a+.104*s),.14)
      }
      radial(navy,-6.184,3.089,a,2.46,1.128,1.08)
      radial(frost,-6.183,3.584,a,2.19,.391,.956)
      radial(red,-6.782,3.793,a,.233,.05,.94)
      radial(brass,-5.649,3.78,a,.134,.051,.898)
      radial(black,-5.027,3.09,a,.19,.94,.94)
      radial(ion,-4.925,3.09,a,.027,.271,.279)
      lamp(ship,blue,-4.87,3.09,a,.9)
    }
  }

  // Outboard freight docks and pressurised modules, separated by open lattice.
  for(let i=0;i<8;i++){
    const a=i*tau/8
    const face=i%2===0
    if(compact){
      radial(face?steel:navy,3.63,1.64,a,7.25,.62,1)
      radial(face?frost:grey,3.63,2,a,6.86,.19,.8)
      for(let j=0;j<11;j++)radial(j%3?warm:ion,.38+j*.61,2.13,a,.23,.044,.56)
      radial(red,1.85,2.14,a,.26,.15,.77)
      radial(steel,7.42,1.62,a,1.57,.47,.76,-.33)
      lamp(ship,amber,8.12,1.69,a,.72)
      continue
    }
    for(let j=0;j<33;j++){
      const x=-.21+j*.247
      radial(random()>.53?grey:navy,x,1.429,a+.15,.21,.14+random()*.277,.165)
      radial(j%5?warm:light,x,1.678,a+.157,.076,.042,.038)
    }
    if(face){
      for(const s of [-1,1]){
        pipe(grey,polar(.057,1.979,a+.175*s),polar(7.699,1.748,a+.147*s),.106)
        for(let j=0;j<11;j++){
          const x=.113+j*.645
          pipe(steel,polar(x,1.438,a+.147*s),polar(x+.611,2.092-.03*j,a+.171*s),.052)
        }
      }
      radial(black,1.159,1.933,a,2.161,.626,.781)
      radial(black,5.953,1.944,a,2.244,.632,.821)
      radial(steel,3.633,1.874,a,7.263,.236,.739)
      // Recessed service lights sit between two tapered, offset armour rails.
      for(const s of [-1,1]){
        const b=a+s*.295
        radial(navy,3.09,1.842,b,5.966,.49,.368)
        radial(frost,1.02,2.066,b,1.97,.183,.421,.068)
        radial(grey,4.74,2.037,b,2.71,.167,.387,-.027)
        radial(brass,5.52,2.116,b,.215,.062,.397)
        for(let j=0;j<24;j++){
          const x=.29+j*.235
          radial(steel,x,1.932,a+s*.389,.159,.193,.148,-.4)
          if(j%3)radial(j%4?warm:light,x,2.029,a+s*.39,.067,.039,.093)
        }
        pipe(steel,polar(2.024,2.096,b),polar(3.491,2.047,b),.049)
        pipe(ion,polar(2.024,2.114,b+s*.039),polar(3.492,2.079,b+s*.039),.019)
      }
      for(let j=0;j<12;j++){
        const x=.327+j*.577
        const gap=j>=4&&j<8
        radial(gap?navy:j===9?red:frost,x,gap?2.105:2.293,a,.514,gap?.046:.211,.912)
        if(!gap)radial(steel,x,2.406,a,.351,.057,.679)
        for(let k=-2;k<=2;k++)radial(k%2?warm:light,x+.079*k,gap?2.149:2.452,a,.045,.024,.04)
      }
      for(const s of [-1,1]){
        radial(black,3.535,2.262,a+.211*s,5.723,.354,.139)
        radial(ion,3.509,2.449,a+.211*s,5.688,.032,.041)
      }
      for(let j=0;j<6;j++)approach.push(lamp(ship,amber,2.49+.388*j,2.212,a,.434))
      radial(steel,7.288,1.945,a,1.496,.45,.881,-.341)
      radial(frost,7.316,2.192,a,1.6,.124,.812,-.341)
      radial(black,7.994,1.698,a,.08,.512,.619)
      for(let j=0;j<5;j++)radial(j%2?light:warm,8.05,1.528+j*.082,a,.031,.042,.398)
      lamp(ship,amber,8.136,1.69,a,.87)
      // Emergency pods in paired banks on the spine.
      for(let j=0;j<3;j++){
        const x=1.03+j*1.031
        drum(j===2?brass:grey,x,1.717*Math.cos(a+.491),1.717*Math.sin(a+.491),.942,.322)
        drum(black,x+.29,1.717*Math.cos(a+.491),1.717*Math.sin(a+.491),.056,.334)
      }
    }else{
      for(let j=0;j<6;j++){
        const x=4.28+j*.48
        radial(j%3?steel:frost,x,1.731,a,.431,.434,.692)
        radial(black,x,1.956,a,.313,.044,.517)
        for(let k=-1;k<2;k++)radial(warm,x+.079*k,1.979,a,.031,.022,.246)
      }
      radial(steel,7.68,1.48,a,2.181,.35,.639,-.22)
      radial(frost,7.61,1.63,a,2.098,.136,.648,-.22)
      radial(navy,8.422,1.288,a,1.736,.26,.31,-.113)
      radial(steel,9.281,1.192,a,1.41,.093,.112)
      radial(kit.signal,9.994,1.192,a,.05,.078,.061)
      lamp(ship,signals.red,10.003,1.193,a,.292)
    }
  }
  // The telescope array sits inside a recessed forward shield.
  for(let i=0;i<28;i++){
    const a=tau*i/28
    radial(i%7===0?red:frost,8.533,1.062,a,.784,.209,.213,-.234)
    radial(steel,8.905,.966,a,.169,.154,.179)
    radial(i%3?warm:light,9.003,.99,a,.019,.033,.092)
  }
  drum(black,8.746,0,0,.139,.943)
  drum(ion,8.83,0,0,.036,.788)
  drum(navy,8.863,0,0,.059,.729)
  drum(steel,8.945,0,0,.102,.579,.479)
  drum(black,9.045,0,0,.157,.431)
  drum(light,9.137,0,0,.027,.264)
  lamp(ship,blue,9.47,0,0,1.626)
  const lens=lamp(ship,blue,9.465,0,0,1)
  lens.scale.set(3.9,.144,1)
  finish()
  const thrust=propulsion(ship,kit.finish())
  return (time,charge,jump)=>{
    thrust(time,charge*.22+jump*.78)
    rear(time,.056)
    forward(time,-.074)
    signals.red.opacity=.38+.62*Math.pow(.5+.5*Math.sin(time*4),6)
    approach.forEach((lamp,i)=>{
      const wave=Math.pow(.5+.5*Math.cos((i%6/6+time*.53)*tau),6)
      lamp.scale.setScalar(.36+.18*wave+charge*(.46+wave*.37))
    })
  }
}
