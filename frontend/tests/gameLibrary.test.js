import { test } from 'node:test'
import assert from 'node:assert/strict'
import { safeGameUrl, gameHours, gameRequest } from '../src/utils/gameLibrary.js'
test('game URLs reject script, credential and protocol-relative links while preserving local image paths', () => {
 for (const url of ['javascript:alert(1)', 'data:text/html,test', '//evil.test/a', 'https://u:p@example.test/', 'https://example.test/\nkey']) assert.equal(safeGameUrl(url), null)
 assert.equal(safeGameUrl('/images/cover.png', true), '/images/cover.png')
 assert.equal(safeGameUrl('https://store.steampowered.com/app/730/'), 'https://store.steampowered.com/app/730/')
})
test('unavailable hours are distinct from an actual zero and display precision is bounded', () => {
 for (const value of [null, undefined, NaN, -1, '120']) assert.equal(gameHours(value), null)
 assert.equal(gameHours(0), '0'); assert.equal(gameHours(125), '2.1')
})
test('editing a Steam game sends manual overrides rather than copying automatic fields into overrides', () => {
 const request = gameRequest({ displayNameOverride: null, coverUrlOverride: null, steamAppId: 730, name: 'Auto', coverUrl: 'https://example.test/auto.jpg', playtimeMinutes: 100, visible: false, keepWhenMissing: true })
 assert.equal(request.displayName, ''); assert.equal(request.coverUrl, ''); assert.equal(request.visible, false); assert.equal(request.keepWhenMissing, true); assert.equal(request.playtimeMinutes, undefined)
})
