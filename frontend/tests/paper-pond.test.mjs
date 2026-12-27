import test from 'node:test'
import assert from 'node:assert/strict'
import { Group, Raycaster, Vector3, SpriteMaterial } from 'three'
import { buildCrossing, buildQuays, ferry, riverLights } from '../src/cosmos/PaperCraft.js'
import { pondSky } from '../src/utils/rainPond.js'

test('each arch clears the water and supports a continuous walkable deck', () => {
  const crossing = new Group()
  buildCrossing(crossing)
  for (const x of [-1.58, 0, 1.58]) {
    const ray = new Raycaster(new Vector3(x, .2, 3), new Vector3(0, 0, -1))
    assert.equal(ray.intersectObject(crossing).length, 0)
    ray.ray.origin.y = .54
    assert.ok(ray.intersectObject(crossing).length)
  }
  for (let i = -24; i <= 24; i++) {
    const down = new Raycaster(new Vector3(i / 10, 2, 0), new Vector3(0, -1, 0))
    const ground = down.intersectObject(crossing)[0]
    assert.ok(ground && ground.point.y > .66 && ground.point.y < .69)
  }
})

test('all baked bridge, quay and ferry geometry has finite positions and normals', () => {
  const stage = new Group()
  const light = new SpriteMaterial()
  buildCrossing(stage)
  buildQuays(stage, light)
  riverLights(stage, light)
  ferry(stage, light, 0, 0, 0)
  stage.traverse(object => {
    if (!object.isMesh) return
    for (const key of ['position', 'normal']) {
      assert.ok(object.geometry.getAttribute(key).array.every(Number.isFinite), key)
    }
  })
})

test('the pond distinguishes snow showers, rain, fog and unavailable data', () => {
  assert.deepEqual([0, 3, 48, 63, 75, 80, 85, 95, null].map(pondSky),
    ['sun','cloud','mist','rain','snow','rain','snow','rain','neutral'])
})
