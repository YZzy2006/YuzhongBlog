import { StateEffect, StateField } from '@codemirror/state'

const setPosition = StateEffect.define()
const imagePosition = StateField.define({
  create: () => null,
  update(position, transaction) {
    if (position !== null) position = transaction.changes.mapPos(position, 1)
    for (const effect of transaction.effects) {
      if (effect.is(setPosition)) position = effect.value
    }
    return position
  }
})

// CodeMirror maps this bookmark through edits without following later cursor moves.
export function trackImageInsertion(view, atEnd = false) {
  if (view.state.field(imagePosition, false) === undefined) {
    view.dispatch({ effects: StateEffect.appendConfig.of(imagePosition) })
  }
  view.dispatch({
    effects: setPosition.of(atEnd ? view.state.doc.length : view.state.selection.main.head)
  })
  return {
    position: () => view.state.field(imagePosition),
    clear: () => view.dispatch({ effects: setPosition.of(null) })
  }
}
