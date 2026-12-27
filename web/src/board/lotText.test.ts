import { expect, test } from 'vitest'
import type { Buyer, LotDate } from '../api/types'
import { badDaysText, changeText, firmText, windowText, workText } from './lotText'

const buyers: Buyer[] = [{ id: 'PAPER', name: 'Paper mill', x: 0, y: 0, dailyTonnes: 45, totalTonnes: 400 }]

test('shows the window as dates', () => {
  const lot = { id: 'L01', village: 'Keharpur', x: 0, y: 0, tonnes: 20, readyDay: 7, sowByDay: 13, callRank: 1 }
  expect(windowText(lot)).toBe('Baler can start 27 Oct, sow by 2 Nov')
})

test('shows both machines for a collected lot', () => {
  const plan = { lotId: 'L01', balerId: 'B1', baleDay: 8, buyerId: 'PAPER', liftDay: 9 }
  expect(workText(plan, buyers)).toBe('Baler B1 on 28 Oct, truck on 29 Oct to Paper mill')
})

test('says when a packed lot gets no truck', () => {
  const plan = { lotId: 'L01', balerId: 'B1', baleDay: 8, buyerId: null, liftDay: null }
  expect(workText(plan, buyers)).toBe('Baler B1 on 28 Oct, but no truck in time')
})

test('says when a lot is not collected', () => {
  const plan = { lotId: 'L01', balerId: null, baleDay: null, buyerId: null, liftDay: null }
  expect(workText(plan, buyers)).toBe('Not collected in this plan')
})

const date: LotDate = {
  lotId: 'L01',
  token: 't',
  status: 'HELD',
  clearByDay: 9,
  pakki: true,
  percent: 94,
  dayCounts: [],
  earlyNo: null,
  oldClearByDay: 9,
}

test('says how firm a date is', () => {
  expect(firmText(date)).toBe('Pakki: held in 94 of 100 test seasons')
  expect(firmText({ ...date, pakki: false, percent: 71 })).toBe(
    'Kacchi, still provisional: held in 71 of 100 test seasons',
  )
  expect(firmText({ ...date, status: 'REFUSED', clearByDay: null, pakki: false, percent: null })).toBe('')
})

test('takes the test rates from the API', () => {
  const text = badDaysText({
    seasons: 2000,
    breakdownChance: 35,
    breakdownMaxDays: 3,
    wetDayChance: 40,
    lateLotChance: 15,
    lateMaxDays: 2,
    missingTruckChance: 10,
    firmPercent: 90,
  })
  for (const part of ['2,000', '35%', '40%', '15%', '10%', '90 of 100', 'assumptions']) expect(text).toContain(part)
})

test('says what a repair did to a date', () => {
  expect(changeText(date)).toBe('Date holds')
  expect(changeText({ ...date, status: 'MOVED', clearByDay: 11 })).toBe('Date moved from 29 Oct to 31 Oct')
  expect(changeText({ ...date, status: 'REFUSED', clearByDay: null })).toBe('Date lost, it was 29 Oct')
  expect(changeText({ ...date, status: 'REFUSED', clearByDay: null, oldClearByDay: null })).toBe('')
  expect(changeText({ ...date, status: 'PROMISED', oldClearByDay: null })).toBe('')
})
