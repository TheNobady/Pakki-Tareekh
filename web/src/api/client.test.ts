import { afterEach, expect, test, vi } from 'vitest'
import { getSeason } from './client'

afterEach(() => vi.unstubAllGlobals())

function serverAnswers(body: string, status: number) {
  vi.stubGlobal('fetch', async () => new Response(body, { status }))
}

test('returns the season', async () => {
  serverAnswers('{"id":"abc"}', 200)
  expect(await getSeason('abc')).toEqual({ id: 'abc' })
})

test('keeps the code and message from the API', async () => {
  serverAnswers('{"code":"NOT_FOUND","detail":"This season does not exist."}', 404)
  await expect(getSeason('abc')).rejects.toMatchObject({
    code: 'NOT_FOUND',
    message: 'This season does not exist.',
  })
})

test('gives a plain message when the answer is not JSON', async () => {
  serverAnswers('<h1>Bad gateway</h1>', 502)
  await expect(getSeason('abc')).rejects.toMatchObject({ code: 'UNKNOWN' })
})

test('gives a plain message when there is no connection', async () => {
  vi.stubGlobal('fetch', async () => {
    throw new TypeError('Failed to fetch')
  })
  await expect(getSeason('abc')).rejects.toMatchObject({ code: 'OFFLINE' })
})
