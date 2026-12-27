import { test } from 'node:test'
import assert from 'node:assert/strict'
import { momentImages } from '../src/utils/momentImages.js'

test('timeline uses its own cover first, with the original gallery order and no duplicates', () => {
  assert.deepEqual(momentImages({ coverImage:' /lead.jpg ', images:'["/second.jpg","/lead.jpg"," /second.jpg ",null]' }), ['/lead.jpg','/second.jpg'])
})
test('timeline can use a gallery without a cover, or keep its cover if the gallery is corrupt', () => {
  assert.deepEqual(momentImages({ images:[false,'', '/first.png', '/last.png'] }), ['/first.png','/last.png'])
  assert.deepEqual(momentImages({ coverImage:'/cover.jpg', images:'[' }), ['/cover.jpg'])
  assert.deepEqual(momentImages({ images:'{}' }), [])
  assert.deepEqual(momentImages(null), [])
})
