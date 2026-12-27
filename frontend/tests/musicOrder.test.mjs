import assert from 'node:assert/strict'
import test from 'node:test'
import { createMusicOrder } from '../src/utils/musicOrder.js'

const playlist = [{ id: 1 }, { id: 2 }, { id: 'bilibili-1' }, { id: 4 }]
function player(mode, bad = []) {
  const order = createMusicOrder(() => 0)
  const unavailable = new Set(bad)
  return (current, ended = true, direction = 1) =>
    order.choose({ playlist, current, mode, ended, direction, unavailable })
}
test('list loops in both directions and passes failed sources', () => {
  const next = player('loop', [2])
  assert.equal(next(0), 2)
  assert.equal(next(3), 0)
  assert.equal(next(0, false, -1), 3)
  assert.equal(next(2, false, -1), 0)
})
test('only a natural end repeats the same track in single mode', () => {
  const next = player('single')
  assert.equal(next(2), 2)
  assert.equal(next(2, false), 3)
  assert.equal(player('single', [2])(1), -1)
})
test('shuffle covers each playable song once, avoids consecutive repeats, and remembers previous', () => {
  const next = player('random', [2])
  const round = [2]
  round.push(next(round.at(-1)))
  round.push(next(round.at(-1)))
  assert.deepEqual(new Set(round), new Set([0, 2, 3]))
  const following = next(round.at(-1))
  assert.notEqual(following, round.at(-1))
  assert.equal(next(following, false, -1), round.at(-1))
})
test('one available song loops, a fully unavailable queue stops', () => {
  for (const mode of ['loop','random']) {
    assert.equal(player(mode, [1, 2, 4])(2), 2)
    assert.equal(player(mode, playlist.map(s => s.id))(0), -1)
  }
})
