import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderToStaticMarkup } from 'react-dom/server'
import { MemoryRouter } from 'react-router'
import { expect, test } from 'vitest'
import type { Farmer } from './api/types'
import { App } from './App'

function open(path: string, client = new QueryClient()) {
  return renderToStaticMarkup(
    <QueryClientProvider client={client}>
      <MemoryRouter initialEntries={[path]}>
        <App />
      </MemoryRouter>
    </QueryClientProvider>,
  )
}

test.each([
  ['/', 'Now waiting does too.'],
  ['/new', 'Open a mock season'],
  ['/season/123', 'Loading the season…'],
  ['/f/abc', 'आपकी तारीख आ रही है…'],
  ['/nothing', 'This page does not exist'],
])('%s opens the right screen, with the mock data label', (path, text) => {
  const html = open(path)
  expect(html).toContain(text)
  expect(html).toContain('Mock data')
})

const farmer: Farmer = {
  lotId: 'L07',
  village: 'Keharpur',
  tonnes: 30,
  status: 'PROMISED',
  clearByDay: 9,
  pakki: true,
  percent: 96,
  baleDay: 7,
  liftDay: 8,
  earlyNo: null,
}

function openFarmer(data: Farmer) {
  const client = new QueryClient()
  client.setQueryData(['farmer', 'abc'], data)
  return open('/f/abc', client)
}

test('a farmer with a date sees it in Hindi first, with both machines', () => {
  const html = openFarmer(farmer)
  for (const text of ['>29<', 'आपका खेत इस तारीख तक खाली हो जाएगा।', 'बेलर आएगा', 'ट्रक आएगा', 'यह नमूना डेटा है।']) {
    expect(html).toContain(text)
  }
})

test('a farmer with an early no sees the reason and what to do, but no date', () => {
  const html = openFarmer({
    ...farmer,
    status: 'REFUSED',
    clearByDay: null,
    baleDay: null,
    liftDay: null,
    earlyNo: 'NO_BALER',
  })
  expect(html).toContain('हम इस बार समय पर पराली नहीं उठा सकते।')
  expect(html).toContain('कोई बेलर खाली नहीं है।')
  expect(html).toContain('सुपर सीडर')
  expect(html).not.toContain('बेलर आएगा')
})

test('after a repair, the farmer reads whether the date changed', () => {
  expect(openFarmer({ ...farmer, status: 'HELD' })).toContain('आपकी तारीख नहीं बदली है।')
  expect(openFarmer({ ...farmer, status: 'MOVED' })).toContain('आपकी तारीख बदल गई है।')
  expect(openFarmer(farmer)).not.toContain('आपकी तारीख नहीं बदली है।')
})

test('a date that is not firm is marked, and never gets the stamp', () => {
  const html = openFarmer({ ...farmer, status: 'HELD', pakki: false, percent: 71 })
  expect(html).toContain('100 में से 71 है।')
  expect(html).not.toContain('border-4')
  expect(openFarmer({ ...farmer, status: 'HELD' })).toContain('border-4')
})
