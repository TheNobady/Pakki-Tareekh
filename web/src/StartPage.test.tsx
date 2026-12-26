import { renderToStaticMarkup } from 'react-dom/server'
import { expect, test } from 'vitest'
import { StartPage } from './StartPage'

test('start page shows the heading and the mock data label', () => {
  const html = renderToStaticMarkup(<StartPage />)
  expect(html).toContain('One firm date for every field')
  expect(html).toContain('Mock data')
})
