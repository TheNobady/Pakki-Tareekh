import { expect, test } from 'vitest'
import type { Buyer, LotDate } from '../api/types'
import { changeText, windowText, workText } from './lotText'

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

test('says what a repair did to a date', () => {
  const date: LotDate = { lotId: 'L01', token: 't', status: 'HELD', clearByDay: 9, earlyNo: null, oldClearByDay: 9 }
  expect(changeText(date)).toBe('Date holds')
  expect(changeText({ ...date, status: 'MOVED', clearByDay: 11 })).toBe('Date moved from 29 Oct to 31 Oct')
  expect(changeText({ ...date, status: 'REFUSED', clearByDay: null })).toBe('Date lost, it was 29 Oct')
  expect(changeText({ ...date, status: 'REFUSED', clearByDay: null, oldClearByDay: null })).toBe('')
  expect(changeText({ ...date, status: 'PROMISED', oldClearByDay: null })).toBe('')
})
