export const finish = 154
export const gaps = [[37,39.4],[82,84.5],[134,136.5]]
export const hurdles = [15,55,97,121,145]
export const posts = [
  [26,0,0],[47,-2.2,0],[47,2.2,0],[68,0,2.7],
  [75,2.4,0],[105,-2.4,0],[105,0,0],[114,0,2.3],[128,2.4,0]
]
export const checkpoints = [0,20,42,61,87,100,117,139]
export const postX = ([s,x,amplitude],time) => x + Math.sin(time*2.3+s)*amplitude

export function newRace() {
  return { time:0, done:false, place:0, runners:[0,-2.6,2.6,-1.3,1.3].map((x,i) => ({
    x, y:0, s:i ? 1.8+(i>2 ? 1.8 : 0) : 0, speed:[7.8,7,6.7,6.25,5.85][i],
    vy:0, vx:0, wait:0, checkpoint:0, faults:0, rank:0, jumpBuffer:0
  })) }
}

// All racers use the same collision geometry. Bots aim for gaps between pillars
// and time jumps from distance to takeoff, with a small reaction delay.
function steerBot(r, time) {
  const near = posts.find(([s]) => s > r.s-1.6 && s < r.s+10)
  const goal = near ? (near[0]===47 ? 0 : near[0]===105 ? 2.65 :
    postX(near,time+(near[0]-r.s)/r.speed) >= 0 ? -2.65 : 2.65) : Math.sin(r.speed*4+r.s*.11)*2
  if (hurdles.some(s => s-r.s>0 && s-r.s<r.speed*.35) ||
      gaps.some(([s]) => s-r.s>0 && s-r.s<r.speed*.19)) r.jumpBuffer=.08
  return Math.min(1, Math.max(-1,(goal-r.x)*1.6))
}
export function stepRace(race, dt, direction) {
  if (race.done) return
  race.time += dt
  for (const [i,r] of race.runners.entries()) {
    if (r.rank) continue
    if (r.wait>0) {
      r.wait -= dt
      r.y -= dt*7
      if (r.wait<=0) Object.assign(r,{ x:0, s:r.checkpoint, y:0, vx:0, vy:0, wait:0, jumpBuffer:0 })
      continue
    }
    const aim = i ? steerBot(r,race.time) : direction
    r.vx += (aim*7.9-r.vx) * Math.min(1,dt*15)
    r.x = Math.max(-3.92,Math.min(3.92,r.x+r.vx*dt))
    if (r.jumpBuffer>0 && r.y===0) {
      r.vy = 9.6
      r.jumpBuffer = 0
    }
    r.jumpBuffer -= dt
    r.vy -= 24*dt
    r.y = Math.max(0,r.y+r.vy*dt)
    if (!r.y) r.vy = 0
    r.s += dt*r.speed
    if (r.checkpoint<checkpoints.at(-1)) {
      for (const s of checkpoints) if (r.s>=s) r.checkpoint=s
    }
    const pit = gaps.some(([a,b]) => r.s>a+.12 && r.s<b-.12 && r.y===0)
    const hit = hurdles.some(s => Math.abs(r.s-s)<.62 && r.y<.74) ||
      posts.some(post => Math.hypot(post[0]-r.s,postX(post,race.time)-r.x)<1.04)
    if (pit || hit) {
      r.faults++
      r.wait = .64
    }
    if (r.s>=finish) {
      r.rank = ++race.place
      if (!i) race.done = true
    }
  }
}
