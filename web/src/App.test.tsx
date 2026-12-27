import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderToStaticMarkup } from 'react-dom/server'
import { MemoryRouter } from 'react-router'
import { expect, test } from 'vitest'
import { App } from './App'

function open(path: string) {
  return renderToStaticMarkup(
    <QueryClientProvider client={new QueryClient()}>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

test.each([
  ['/', 'Open a mock season'],
  ['/season/123', 'Loading the season…'],
  ['/nothing', 'This page does not exist'],
])('%s opens the right screen, with the mock data label', (path, text) => {
  const html = open(path)
  expect(html).toContain(text)
  expect(html).toContain('Mock data')
})
