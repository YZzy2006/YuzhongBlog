import test from 'node:test'
import assert from 'node:assert/strict'
import { pixelRatio, frameBudget, frameLoop } from '../src/cosmos/FrameBudget.js'

test('HiDPI buffers stay within the frame budget, including portrait and ultrawide',()=>{
  for(const [w,h] of [[390,844],[3440,1440],[1080,2400],[1440,900]]){
    const ratio=pixelRatio(w,h,3,1600000)
    assert.ok(w*h*ratio**2<=1600001)
    assert.ok(Math.max(w,h)*ratio<=1920)
  }
  assert.equal(pixelRatio(390,844,1,1600000),1)
})

test('quality ignores isolated spikes, adapts to sustained delays and recovers',()=>{
  const budget=frameBudget(1000000)
  budget.sample(300)
  budget.sample(16)
  assert.equal(budget.pixels,1000000)
  for(let i=0;i<6;i++) budget.sample(55)
  assert.equal(budget.pixels,650000)
  for(let i=0;i<120;i++) budget.sample(16)
  assert.equal(budget.pixels,1000000)
})

test('one pending frame, no background renders and no catch-up after resume',t=>{
  const pending=new Map(),doc=new EventTarget(),media=new EventTarget()
  let id=0,intersect
  class Observer {
    constructor(fn){ this.fn=fn }
    observe(){}
    disconnect(){}
  }
  const env={
    document:doc,
    matchMedia:()=>media,
    ResizeObserver:Observer,
    IntersectionObserver:class extends Observer {
      observe(){intersect=visible=>this.fn([{isIntersecting:visible}])}
    },
    requestAnimationFrame:fn=>{pending.set(++id,fn);return id},
    cancelAnimationFrame:key=>pending.delete(key)
  }
  for(const [key,value] of Object.entries(env)){
    const original=Object.getOwnPropertyDescriptor(globalThis,key)
    Object.defineProperty(globalThis,key,{value,configurable:true})
    t.after(()=>original ? Object.defineProperty(globalThis,key,original) : delete globalThis[key])
  }
  function step(ms){
    assert.equal(pending.size,1)
    const [key,fn]=pending.entries().next().value
    pending.delete(key)
    fn(ms)
  }
  const gaps=[]
  const loop=frameLoop({},(_,dt,reduce)=>{gaps.push(dt);return reduce ? 0 : 60})
  intersect(true)
  step(100)
  loop.invalidate()
  loop.invalidate()
  step(104)
  step(117)
  assert.deepEqual(gaps,[0,17])
  intersect(false)
  loop.invalidate()
  assert.equal(pending.size,0)
  doc.hidden=true
  intersect(true)
  assert.equal(pending.size,0)
  doc.hidden=false
  doc.dispatchEvent(new Event('visibilitychange'))
  step(2000)
  assert.equal(gaps.at(-1),0)
  media.matches=true
  media.dispatchEvent(new Event('change'))
  step(2100)
  assert.equal(pending.size,0)
  loop.invalidate()
  step(2200)
  assert.equal(pending.size,0)
  loop.dispose()
  loop.invalidate()
  assert.equal(pending.size,0)
})
