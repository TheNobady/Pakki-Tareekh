import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { renderToStaticMarkup } from 'react-dom/server'
import { MemoryRouter } from 'react-router'
import { expect, test } from 'vitest'
import type { Driver, Farmer } from './api/types'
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
  ['/d/abc', 'Getting your jobs…'],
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
  currentDay: 5,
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

const driver: Driver = {
  balerId: 'B1',
  currentDay: 5,
  today: [
    { lotId: 'L07', village: 'Keharpur', tonnes: 30, buyer: null, done: true, canDo: true },
    { lotId: 'L08', village: 'Sonkhera', tonnes: 14, buyer: null, done: false, canDo: true },
  ],
  tomorrow: [{ lotId: 'L09', village: 'Neelwal', tonnes: 40, buyer: null, done: false, canDo: true }],
  stop: null,
  replanning: false,
}

function openDriver(data: Driver) {
  const client = new QueryClient()
  client.setQueryData(['driver', 'abc'], data)
  return open('/d/abc', client)
}

test('a baler driver sees the jobs of today and tomorrow, and can report a breakdown', () => {
  const html = openDriver(driver)
  for (const text of ['Baler B1', '25 October', 'Lot L07', 'Undo', 'Baled', 'Lot L09', 'My machine broke']) {
    expect(html).toContain(text)
  }
  expect(openDriver({ ...driver, stop: { balerId: 'B1', fromDay: 5, days: 4 } })).toContain('from 25 Oct to 28 Oct')
})

test('a repair that a driver started is visible on every driver page', () => {
  expect(openDriver({ ...driver, balerId: 'B2', replanning: true })).toContain('Re-planning the block')
  expect(openDriver(driver)).not.toContain('Re-planning the block')
})

test('a truck driver sees the buyer, and has to wait for the baler', () => {
  const job = { lotId: 'L07', village: 'Keharpur', tonnes: 30, buyer: 'Paper mill', done: false, canDo: false }
  const html = openDriver({ ...driver, balerId: null, today: [job], tomorrow: [] })
  for (const text of ['All trucks', 'To the paper mill', 'Lifted', 'The baler is not done here yet.']) {
    expect(html).toContain(text)
  }
  expect(html).not.toContain('My machine broke')
})
