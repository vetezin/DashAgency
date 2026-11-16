const { test } = require('node:test')
const assert = require('node:assert/strict')
const fs = require('node:fs')
const read = path => fs.readFileSync(path, 'utf8')

test('content entrance is short and does not transform fixed modal ancestors', () => {
  const css = read('app/globals.css')
  assert.match(read('components/dashboard/layout.tsx'), /dashboard-page-enter/)
  assert.match(css, /animation: dashboard-page-enter 160ms/)
  const frames = css.match(/@keyframes dashboard-page-enter\s*\{([\s\S]*?)\n\}/)?.[1]
  assert.ok(frames)
  assert.doesNotMatch(frames, /transform|top:|translate/)
})
test('loaded data fades as a group without stagger or artificial delays', () => {
  for (const path of ['components/dashboard/data-table.tsx', 'components/dashboard/cards.tsx', 'app/dashboard/page.tsx']) {
    assert.match(read(path), /dashboard-data-enter/)
  }
  const css = read('app/globals.css')
  assert.match(css, /animation: dashboard-data-enter 140ms/)
  assert.match(css, /prefers-reduced-motion: reduce[\s\S]*\.dashboard-page-enter[\s\S]*\.dashboard-data-enter[\s\S]*animation: none/)
})
