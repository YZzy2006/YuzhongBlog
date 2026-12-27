// One 360 × 300 water surface. Paint the pond bed and floating plants once.
const tau = Math.PI * 2
const { sin, cos } = Math
function dot(c,x,y,r,color) {
  c.fillStyle = color
  c.beginPath()
  c.arc(x,y,r,0,tau)
  c.fill()
}
function wash(c,x,y,r,color) {
  const g=c.createRadialGradient(x,y,0,x,y,r)
  g.addColorStop(0,color)
  g.addColorStop(1,color.slice(0,7)+'00')
  dot(c,x,y,r,g)
}
function leaf(c,x,y,r,angle) {
  c.save()
  c.translate(x,y)
  c.rotate(angle)
  c.scale(r,r*.89)
  const g=c.createLinearGradient(-.5,-1,.3,1)
  g.addColorStop(0,'#d7e88c')
  g.addColorStop(.32,'#80bd75')
  g.addColorStop(1,'#247065')
  c.beginPath()
  c.arc(0,0,1,.2,tau-.21)
  c.lineTo(-.08,0)
  c.closePath()
  c.shadowColor='#001d29aa'
  c.shadowBlur=16
  c.shadowOffsetY=14
  c.fillStyle=g
  c.fill()
  c.shadowColor='transparent'
  c.lineWidth=.026
  c.strokeStyle='#fffeb25e'
  c.stroke()
  for(let i=1;i<17;i++){
    const a=i*tau/17
    c.beginPath()
    c.moveTo(-.08,0)
    c.quadraticCurveTo(.56*cos(a+.13),.56*sin(a+.13),.94*cos(a),.94*sin(a))
    c.lineWidth=.012
    c.stroke()
  }
  for(const [dx,dy,s] of [[-.1,.02,.11],[-.32,.15,.04],[.36,-.54,.058]]){
    dot(c,dx,dy+.03,s,'#175957aa')
    dot(c,dx,dy,s,'#b9f6cfab')
    dot(c,dx-.02,dy-.02,s*.44,'#ffffed')
  }
  c.restore()
}
function lotus(c,x,y,size) {
  c.save()
  c.translate(x,y)
  c.scale(size,size*.85)
  wash(c,0,6,34,'#031f39bb')
  for(let i=0;i<24;i++){
    c.rotate(2.4)
    const h=26-i*.68
    const g=c.createLinearGradient(0,0,0,-h)
    g.addColorStop(0,'#ffdb96')
    g.addColorStop(.44,'#fff9de')
    g.addColorStop(1,i%3?'#ff8da2':'#ffc2cc')
    c.fillStyle=g
    c.beginPath()
    c.moveTo(0,0)
    c.bezierCurveTo(-8,-3,-5,-h*.72,0,-h)
    c.bezierCurveTo(5,-h*.72,8,-3,0,0)
    c.fill()
    c.strokeStyle='#a3334c42'
    c.lineWidth=.6
    c.stroke()
  }
  dot(c,0,0,5,'#f89b28')
  for(let i=0;i<11;i++)dot(c,4*cos(i*2.4),4*sin(i*2.4),1.3,'#ffeb83')
  c.restore()
}

function scenery(canvas, plants) {
  const layer=document.createElement('canvas')
  layer.width=canvas.width
  layer.height=canvas.height
  const c=layer.getContext('2d')
  c.scale(canvas.width/360,canvas.height/300)
  if(plants){
    for(const item of [[-5,48,43,.8],[70,-4,39,1.3],[43,49,27,-.7],[98,30,14,.4],[14,96,17,-.5],
      [365,220,36,2.8],[278,301,36,-1.6],[308,265,27,3.8],[349,294,34,-2],[240,277,13,-1]]) leaf(c,...item)
    lotus(c,41,34,1.19)
    lotus(c,322,251,.86)
    lotus(c,83,17,.51)
    return layer
  }
  const water=c.createLinearGradient(80,0,230,300)
  water.addColorStop(0,'#247e78')
  water.addColorStop(.48,'#075065')
  water.addColorStop(1,'#092437')
  c.fillStyle=water
  c.fillRect(0,0,360,300)
  wash(c,292,14,186,'#64d9b999')
  wash(c,54,229,130,'#158d9588')
  let seed=723
  const random=()=>((seed=seed*16807%2147483647)/2147483647)
  for(let i=0;i<170;i++){
    const x=random()*410-25, y=random()*332-16
    const r=4+random()*26
    wash(c,x,y,r,random()>.46?'#9aeccc1a':'#011e3530')
    if(i%4===0){
      c.beginPath()
      c.ellipse(x,y,r*1.25,r*.74,-.4,.6,2.35)
      c.lineWidth=random()*1.5
      c.strokeStyle='#c7ffee19'
      c.stroke()
    }
  }
  for(let i=0;i<600;i++)dot(c,random()*360,random()*300,random()*.85,'#b9fff43b')
  return layer
}

// Joint angles lag behind the head, with a travelling wave strongest at the tail.
function koi(c,fish) {
  const {x,y,a,size,gold,phase,bend}=fish
  const wave=sin(phase)
  const sway=wave*7+bend*6
  const tail=sin(phase-1.1)*13+bend*12
  c.save()
  c.translate(x,y)
  c.rotate(a)
  c.scale(size,size)
  if(gold) wash(c,-27,0,49,'#ffd04b8a')
  const body=new Path2D()
  body.moveTo(4,0)
  body.bezierCurveTo(3,-14,-17,-15,-32,-11)
  body.bezierCurveTo(-52,-7+sway,-53,-3+tail,-68,tail-2)
  body.lineTo(-68,tail+2)
  body.bezierCurveTo(-53,3+tail,-52,7+sway,-32,11)
  body.bezierCurveTo(-17,15,3,14,4,0)
  c.save()
  c.translate(10*sin(a),10*cos(a))
  c.fillStyle='#011f3566'
  c.fill(body)
  c.restore()
  for(const s of [-1,1]){
    c.save()
    c.scale(1,s)
    const finColor=gold?'#ffe483e6':'#fff5dfc9'
    c.fillStyle=finColor
    c.strokeStyle='#fffcdaac'
    c.lineWidth=.6
    c.save()
    c.translate(-16,8)
    c.rotate(.19*sin(phase+.7))
    c.beginPath()
    c.moveTo(0,0)
    c.quadraticCurveTo(-5,15,-19,13)
    c.quadraticCurveTo(-18,4,-7,0)
    c.fill()
    for(let j=1;j<5;j++){
      c.beginPath()
      c.moveTo(-3,0)
      c.lineTo(-5-j*3,7+j*1.45)
      c.stroke()
    }
    c.restore()
    c.translate(-65,tail*s)
    c.rotate((tail-sway)*s*-.038)
    c.beginPath()
    c.moveTo(0,-2)
    c.bezierCurveTo(-7,0,-12,11,-26,12+wave*s*3)
    c.quadraticCurveTo(-18,0,-8,-1)
    c.fill()
    c.stroke()
    c.restore()
  }
  c.save()
  c.clip(body)
  c.fillStyle=gold?'#ffbe1b':fish.silver?'#d9efff':'#fffcee'
  c.fillRect(-78,-40,88,80)
  const orange=gold?'#fff18c':fish.silver?'#335275':'#ee451e'
  for(const [px,py,r] of [[-8,0,6],[-21,-7,8],[-28,-4,7],[-32,2,5],[-39,8,7],[-52,-2+sway,5],[-61,tail,4]]){
    dot(c,px,py,r,orange)
  }
  if(fish.ink){
    for(const [px,py,r] of [[-15,7,6],[-25,-9,4],[-37,-4,5],[-45,3,3],[-57,tail,3]])dot(c,px,py,r,'#263039')
  }
  c.beginPath()
  for(let i=0;i<12;i++)for(let j=-2;j<=2;j++){
    const sx=-16-i*3.4, sy=j*4+i%2*2+sway*i*i/190
    c.moveTo(sx+2.7*cos(2.38),sy+2.7*sin(2.38))
    c.arc(sx,sy,2.7,2.38,3.92)
  }
  c.lineWidth=gold ? .8 : .5
  c.strokeStyle=gold?'#fffde9cc':'#fffdd673'
  c.stroke()
  const sheen=c.createLinearGradient(0,-12,0,12)
  for(const [p,v] of [[0,'#71353765'],[.33,'#fffbd75c'],[.61,'#ffefa700'],[1,'#80343565']])sheen.addColorStop(p,v)
  c.fillStyle=sheen
  c.fillRect(-70,-23,80,46)
  c.restore()
  for(const s of [-1,1]){
    dot(c,-4.7,s*7,1.85,'#472c23')
    dot(c,-4.2,s*7,.67,'#ffffee')
  }
  c.beginPath()
  c.moveTo(-23,0)
  c.quadraticCurveTo(-32,-3,-51,sway*.6)
  c.strokeStyle='#fffde6b0'
  c.lineWidth=1.25
  c.stroke()
  c.restore()
}

// Match the WMO codes used by the weather card. Rain stays above the water.
export function pondSky(code) {
  if (code == null) return 'neutral'
  if ((code>=71 && code<=77) || code===85 || code===86) return 'snow'
  if (code>=51) return 'rain'
  if (code===45 || code===48) return 'mist'
  return code>=2 ? 'cloud' : 'sun'
}

function atmosphere(c,sky,night,time) {
  if(sky==='rain'){
    c.beginPath()
    for(let i=0;i<36;i++){
      const y=(i*113+time*(155+i%5*24))%330-15
      const x=(i*139+65-y*.23)%391
      c.moveTo(x,y)
      c.lineTo(x-2-i%3,y+8+i%3*4)
    }
    c.lineWidth=1
    c.strokeStyle='#bce9ff73'
    c.stroke()
  } else if(sky==='snow'){
    for(let i=0;i<42;i++){
      const x=i*149%360+7*sin(i+time*.7)
      const y=(i*73+time*(11+i%6*3))%314-7
      dot(c,x,y,.85+i%3*.52,'#faffffcf')
    }
  }
  if(night && sky!=='rain' && sky!=='snow'){
    for(let i=0;i<14;i++){
      const x=180+162*sin(i*166.3)+10*sin(time*.4+i), y=149+136*cos(i*16.7)+6*sin(time+i)
      c.globalAlpha=.55+.43*cos(time*1.8+i*5)
      wash(c,x,y,8,'#ffeb8099')
      dot(c,x,y,1.4,'#fffbd2')
    }
    c.globalAlpha=1
  }
}

export function createPond(canvas) {
  const c=canvas.getContext('2d',{alpha:false})
  const bed=scenery(canvas,false), plants=scenery(canvas,true)
  const fish=[[179,93,.4,1.18],[169,206,-2.7,.98],[241,150,2.04,.78]].map(([x,y,a,size],i)=>({
    x,y,a,size,phase:i*2,bend:0,ink:i===1,silver:i===2
  }))
  const ripples=[],food=[]
  let time=0, sky='neutral', night=false
  const feeds=[]
  function setWeather(code,dark) {
    sky=pondSky(code)
    night=dark
  }
  function feed(u,v,still) {
    const x=u*360,y=v*300
    if(still){ food.length=0; ripples.length=0 }
    if(ripples.length>=5)ripples.shift()
    ripples.push({x,y,born:time})
    for(let i=0;i<5;i++)food.push({x:x+cos(i*2.4)*i*4,y:y+sin(i*2.4)*i*4,born:time})
    if(food.length>20)food.splice(0,food.length-20)
    if(fish.length===4) return false
    const now=performance.now()
    while(feeds.length && now-feeds[0]>12000) feeds.shift()
    feeds.push(now)
    if(feeds.length<5) return false
    fish.push({x:114,y:185,a:-.57,size:1.24,phase:1,bend:0,gold:true})
    return true
  }
  function draw(dt) {
    time+=dt
    c.setTransform(canvas.width/360,0,0,canvas.height/300,0,0)
    c.drawImage(bed,0,0,360,300)
    if(night || sky!=='neutral'){
      c.fillStyle=night?'#00153591':sky==='sun'?'#63ddd026':sky==='rain'?'#31487459':'#9cbacc30'
      c.fillRect(0,0,360,300)
    }
    if(sky==='sun' && !night) wash(c,237,17,154,'#fff99961')
    if(sky==='mist' || sky==='snow') wash(c,110,39,230,'#d5edff77')
    while(food.length && time-food[0].born>6)food.shift()
    fish.forEach((f,i)=>{
      const phase=time*.39+i*tau/fish.length
      let tx=180+118*cos(phase),ty=150+94*sin(phase*1.3)
      let nearest=Infinity
      for(let j=food.length-1;j>=0;j--){
        const pellet=food[j]
        const d=Math.hypot(f.x-pellet.x,f.y-pellet.y)
        if(d<10 && dt) food.splice(j,1)
        else if(d<nearest){ nearest=d; tx=pellet.x; ty=pellet.y }
      }
      tx=Math.max(12,Math.min(348,tx)); ty=Math.max(12,Math.min(288,ty))
      for(const other of fish){
        if(other===f)continue
        const dx=f.x-other.x, dy=f.y-other.y, dist=Math.hypot(dx,dy)
        if(dist<32){ tx+=dx*(32-dist)/12; ty+=dy*(32-dist)/12 }
      }
      const delta=Math.atan2(ty-f.y,tx-f.x)-f.a
      const turn=Math.atan2(sin(delta),cos(delta))
      const limit=food.length?4.6:2.4
      const speed=(food.length?84:31+i*4)*Math.max(.22,cos(turn*.68))
      f.a+=Math.max(-limit*dt,Math.min(limit*dt,turn))
      f.bend+=(turn-f.bend)*dt*3
      f.phase+=dt*(2.6+speed*.045)
      f.x+=cos(f.a)*dt*speed
      f.y+=sin(f.a)*dt*speed
      koi(c,f)
    })
    for(const crumb of food){
      dot(c,crumb.x,crumb.y,2.6,'#a85d26')
      dot(c,crumb.x,crumb.y-.8,2,'#ffd782')
    }
    while(ripples.length && time-ripples[0].born>2.3)ripples.shift()
    for(const r of ripples){
      const age=time-r.born
      for(let i=0;i<2;i++){
        const progress=(age+.16-i*.22)/2
        if(progress<0 || progress>1)continue
        const radius=(1-(1-progress)**2)*64
        c.globalAlpha=(1-progress)**2*.77
        c.beginPath()
        c.ellipse(r.x,r.y,radius,radius*.85,0,0,tau)
        c.strokeStyle='#adffef'
        c.lineWidth=1.2
        c.stroke()
        c.beginPath()
        c.ellipse(r.x,r.y,radius+1.6,radius*.85+1.6,0,.3,2.88)
        c.strokeStyle='#003348'
        c.stroke()
      }
    }
    c.globalAlpha=1
    c.drawImage(plants,0,0,360,300)
    atmosphere(c,sky,night,time)
  }
  return { draw, feed, setWeather }
}
