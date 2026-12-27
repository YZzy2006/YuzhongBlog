// Pre-bake the three static textures. From a Vite dev page, run
// (await import('/src/cosmos/PaperPrints.js')).printSheets()
// and save the WebP files under src/assets/realm/.
export function printSheets() {
  for (const [name,width,height,draw] of [
    ['map',2048,1280,printMap], ['skyline',1536,512,skyline], ['blossom',640,640,blossom]
  ]) {
    const canvas=document.createElement('canvas')
    canvas.width=width
    canvas.height=height
    draw(canvas.getContext('2d'),width,height)
    const file=document.createElement('a')
    file.download='paper-'+name+'.webp'
    file.href=canvas.toDataURL('image/webp',.92)
    file.click()
  }
}

function printMap(ctx,w,h){
  const random=ink(2531)
  const parchment=ctx.createRadialGradient(w*.45,h*.48,20,w*.5,h*.5,w*.59)
  parchment.addColorStop(0,'#fbeed8')
  parchment.addColorStop(.7,'#efd7af')
  parchment.addColorStop(1,'#bf9667')
  ctx.fillStyle=parchment
  ctx.fillRect(0,0,w,h)
  for(let i=0;i<62000;i++){
    ctx.fillStyle=i%2?'#b580452d':'#fffcea91'
    ctx.fillRect(random()*w,random()*h,1+random()*4,1.3)
  }
  ctx.strokeStyle='#987247'
  for(const f of [15,21,32])ctx.strokeRect(f,f,w-2*f,h-2*f)
  ctx.strokeStyle='#8867445c'
  for(let i=0;i<18;i++){
    for(const s of [-1,1]){
      ctx.beginPath()
      ctx.moveTo(w/2+s*(620+i*8),0)
      ctx.bezierCurveTo(w/2+s*(1460+i*6),440,w/2+s*(210+i*14),650,w/2+s*(735+i*11),h)
      ctx.stroke()
    }
  }
  for(const x of [w/2-265,w/2+195]){
    for(let y=0;y<h;y+=14){
      ctx.strokeRect(x,y,70,14)
      ctx.strokeRect(x+(y%28?22:46),y,1,14)
    }
  }
  ctx.save()
  ctx.setLineDash([6,8])
  ctx.lineWidth=2.4
  ctx.strokeStyle='#9c442da6'
  for(const side of [-1,1]){
    for(const offset of [-410,0,424]){
      ctx.beginPath()
      ctx.moveTo(w/2+side*760,h/2+offset)
      ctx.bezierCurveTo(w/2+side*525,h/2+offset-66,w/2+side*280,h/2+offset+200,w/2+side*268,h/2+(offset<0?-182:240))
      ctx.stroke()
    }
  }
  ctx.restore()
  canal(ctx,w,h)
  ctx.save()
  ctx.translate(w-145,h-128)
  ctx.rotate(-.16)
  ctx.strokeStyle=ctx.fillStyle='#a83824cb'
  ctx.lineWidth=6
  ctx.strokeRect(-58,-58,116,116)
  ctx.lineWidth=2
  ctx.strokeRect(-50,-50,100,100)
  ctx.font='bold 44px KaiTi,serif'
  ctx.textAlign='center'
  ctx.fillText('雨巷',0,-7)
  ctx.fillText('郵局',0,38)
  ctx.restore()
  ctx.fillStyle='#7e5535'
  ctx.font='34px Georgia'
  ctx.fillText('N',105,116)
  ctx.beginPath()
  ctx.moveTo(118,128);ctx.lineTo(138,238);ctx.lineTo(118,215);ctx.lineTo(98,238)
  ctx.fill()
  for(const r of [48,53,68]){
    ctx.beginPath()
    ctx.arc(118,190,r,0,Math.PI*2)
    ctx.stroke()
  }
}

function ink(seed) {
  return () => (seed = seed * 16807 % 2147483647) / 2147483647
}
export function canal(c,w,h) {
  const random=ink(1842)
  c.save()
  c.translate(w/2,0)
  const gradient=c.createLinearGradient(-192,0,192,0)
  for(const [at,color] of [[0,'#092d3b'],[.16,'#206275'],[.48,'#288582'],[.8,'#185260'],[1,'#0b3645']]) gradient.addColorStop(at,color)
  c.fillStyle=gradient
  c.fillRect(-192,0,384,h)
  for(let i=0;i<2800;i++){
    const x=random()*352-186,y=random()*h
    c.fillStyle=i%3?'#b5f2d745':'#012b4988'
    c.fillRect(x,y,4+random()*24,.5+random()*1.2)
  }
  for(const side of [-1,1]){
    for(const z of [-5.8,-2.8,-1.4,1.95,3.38,5.9]){
      const y=h*(.5+z/13.75)
      const g=c.createRadialGradient(176*side,y,3,176*side,y,85)
      g.addColorStop(0,'#ffad5491');g.addColorStop(1,'#f19c3000')
      c.fillStyle=g
      c.fillRect(side*90,y-86,side*100,172)
      for(let i=0;i<54;i++) {
        const d=random()
        c.fillStyle=i%3?'#ffc57396':'#fff6aecd'
        c.fillRect(side*(175-d*118),y+(random()-.5)*(15+75*d),side*(7+random()*12),1+random()*2)
      }
    }
  }
  for(let i=0;i<24;i++){
    const x=random()*276-138, y=random()*h
    c.strokeStyle='#ddf9da65'
    c.lineWidth=1.6
    for(const r of [13,21,32]){
      c.beginPath()
      c.ellipse(x,y,r,r*.51,0,.36,Math.PI*1.8)
      c.stroke()
    }
  }
  c.restore()
}

export function skyline(c,w,h) {
  const random=ink(801)
  const disk=c.createLinearGradient(0,0,0,322)
  disk.addColorStop(0,'#fffad3'); disk.addColorStop(1,'#f79554')
  c.fillStyle=disk
  c.beginPath(); c.arc(846,179,149,0,Math.PI*2); c.fill()
  for(let j=0;j<4;j++){
    const ridge=new Path2D()
    ridge.moveTo(0,h)
    for(let i=0;i<=w;i+=4) {
      const y=h*(.49+j*.115) - Math.sin(i*.009+1+j*.6)*75 - Math.sin(i*.029+j*1.1)*31 - Math.sin(i*.066+j)*11
      ridge.lineTo(i,y-random()*8)
    }
    ridge.lineTo(w,h)
    ridge.closePath()
    c.fillStyle=['#a9c7bd','#628e92','#346473','#183e50'][j]
    c.fill(ridge)
    c.strokeStyle=['#ffdfae','#ffe7b5','#b0dad3','#dcbf90'][j]
    c.lineWidth=4
    c.stroke(ridge)
    c.save()
    c.clip(ridge)
    for(let i=0;i<8500;i++) {
      c.fillStyle=i%3?'#ffe9a723':'#092c3a33'
      c.fillRect(random()*w,random()*h,1+random()*4,random()*12)
    }
    c.restore()
  }
  for(const [x,y,s] of [[794,126,1.25],[855,139,.8],[883,168,.55],[748,142,.55]]){
    c.save();c.translate(x,y);c.scale(s,s)
    c.fillStyle='#413c39'
    c.beginPath();c.moveTo(-23,-9)
    c.quadraticCurveTo(-11,-9,0,0);c.quadraticCurveTo(8,-12,25,-12)
    c.quadraticCurveTo(6,-5,0,7);c.quadraticCurveTo(-9,-3,-23,-9)
    c.fill();c.restore()
  }
}

export function blossom(c,w,h) {
  const random=ink(352)
  const tips=[]
  c.translate(w/2,0)
  c.scale(.76,1)
  c.translate(-w/2,0)
  function branch(x,y,a,len,width,depth){
    const xx=x+Math.cos(a)*len, yy=y+Math.sin(a)*len
    c.beginPath();c.moveTo(x,y);c.quadraticCurveTo(x+(xx-x)*.7,(y+yy)*.5,xx,yy)
    c.lineCap='round'
    c.strokeStyle='#ffddb0';c.lineWidth=width+4;c.stroke()
    c.strokeStyle='#553531';c.lineWidth=width;c.stroke()
    if(depth===0){tips.push([xx,yy]);return}
    for(const d of [-1,1]) branch(xx,yy,a*.74-.41+d*(.31+random()*.61),len*(.68+random()*.14),width*.69,depth-1)
  }
  branch(w/2,h,-1.69,154,32,5)
  branch(w/2,h-47,-1.11,123,20,4)
  for(const [x,y] of tips) {
    for(let i=0;i<82;i++){
      const px=x+(random()-.5)*107, py=y+(random()-.5)*72
      c.beginPath()
      c.ellipse(px,py,4+random()*13,4+random()*8,random()*3,0,Math.PI*2)
      c.fillStyle=['#a03b4d','#c64d5e','#eb7674','#ff9b95','#ffbbb0','#ffdec0'][Math.max(0,Math.min(5,Math.floor(random()*3+(y-py)/24+1.4)))]
      c.fill()
      if(i%4===0){
        c.fillStyle='#fff0b8'
        c.fillRect(px-2,py-2,4,4)
      }
    }
  }
}
