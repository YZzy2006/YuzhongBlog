import { test } from 'node:test'
import assert from 'node:assert/strict'
import { EditorState } from '@codemirror/state'
import { trackImageInsertion } from '../src/utils/editorImageInsertion.js'

function editor(doc, anchor, head = anchor) {
  return {
    state: EditorState.create({ doc, selection: { anchor, head } }),
    dispatch(spec) { this.state = this.state.update(spec).state }
  }
}

test('keeps the upload position when the user moves the cursor', () => {
  const view = editor('before after', 6)
  const target = trackImageInsertion(view)
  view.dispatch({ selection: { anchor: 0 } })
  assert.equal(target.position(), 6)
  target.clear()
})

test('maps the upload position through edits before and after it', () => {
  const view = editor('before after', 6)
  const target = trackImageInsertion(view)
  view.dispatch({ changes: { from: 0, insert: 'new ' } })
  assert.equal(target.position(), 10)
  view.dispatch({ changes: { from: view.state.doc.length, insert: ' end' } })
  assert.equal(target.position(), 10)
})

test('uses the end of a selection without replacing selected text', () => {
  const view = editor('before after', 0, 6)
  assert.equal(trackImageInsertion(view).position(), 6)
  assert.equal(view.state.doc.toString(), 'before after')
})

test('defaults to the end when the body has not been focused', () => {
  const view = editor('existing body', 0)
  assert.equal(trackImageInsertion(view, true).position(), 13)
})

test('keeps Chinese and English upload targets independent', () => {
  const zh = editor('中文正文', 2)
  const en = editor('English body', 4)
  const target = trackImageInsertion(zh)
  en.dispatch({ changes: { from: 0, insert: 'New ' } })
  assert.equal(target.position(), 2)
})

test('clears and reuses the bookmark after a failed upload', () => {
  const view = editor('body text', 4)
  const failed = trackImageInsertion(view)
  failed.clear()
  view.dispatch({ selection: { anchor: 0 } })
  assert.equal(trackImageInsertion(view).position(), 0)
})

test('maps a deleted insertion region to a valid remaining position', () => {
  const view = editor('before after', 6)
  const target = trackImageInsertion(view)
  view.dispatch({ changes: { from: 2, to: 9, insert: '' } })
  assert.equal(target.position(), 2)
})
