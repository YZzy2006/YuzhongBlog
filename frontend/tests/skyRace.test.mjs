import test from 'node:test'
import assert from 'node:assert/strict'
import { newRace, stepRace, hurdles, gaps, finish } from '../src/utils/skyRace.js'

test('a clean run passes the full course at different simulation steps', () => {
  for (const dt of [.01,1/120,1/144]) {
    const race = newRace()
    const player = race.runners[0]
    while (!race.done && race.time < 30) {
      const s = player.s
      if (hurdles.some(h => h>s && h-s<2.7) || gaps.some(([g]) => g>s && g-s<1.6)) player.jumpBuffer=.1
      const target = s<32 ? 2.8 : s<62 ? 0 : s<96 ? -3.6 : s<122 ? 3.6 : 0
      stepRace(race,dt,Math.max(-1, Math.min(1,target-player.x)))
    }
    assert.equal(player.faults,0)
    assert.equal(player.rank,1)
    assert.ok(player.s >= finish)
    const time = race.time
    stepRace(race,dt,0)
    assert.equal(race.time,time)
  }
})

test('a missed gap respawns the runner at the last checkpoint and leaves bots racing', () => {
  const race = newRace()
  const player = race.runners[0]
  player.s = gaps[0][0] + .4
  stepRace(race,.01,0)
  assert.equal(player.faults,1)
  for(let i=0;i<64;i++) stepRace(race,.01,0)
  assert.equal(player.s,20)
  assert.equal(player.y,0)
  for(let i=0;i<3200;i++) stepRace(race,.01,0)
  assert.equal(race.place,4)
  assert.equal(race.done,false)
})
