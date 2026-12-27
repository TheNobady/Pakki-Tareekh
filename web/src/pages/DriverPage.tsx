import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Check } from 'lucide-react'
import { useState } from 'react'
import { useParams } from 'react-router'
import { ApiError, getDriver, reportBreakdown, tapJob } from '../api/client'
import type { Driver, Job } from '../api/types'
import { shortDate, longDate } from '../dates'
import { DRIVER_TEXT, type DriverText } from '../driver/driverText'
import type { Language } from '../farmer/farmerText'
import { usePageTitle } from '../ui/usePageTitle'
import { Working } from '../ui/Working'

const LAST_DAY = 15
const bigButton = 'min-h-14 w-full cursor-pointer rounded px-4 text-xl font-bold disabled:cursor-default'

/** One page for a baler driver, or for all truck drivers. Only the jobs and the button differ. */
export function DriverPage() {
  const { token = '' } = useParams()
  const [language, setLanguage] = useState<Language>(DRIVER_TEXT.hi ? 'hi' : 'en')
  const text = DRIVER_TEXT[language] ?? DRIVER_TEXT.en
  usePageTitle(text.today)
  const driver = useQuery({
    queryKey: ['driver', token],
    queryFn: () => getDriver(token),
    // The plan can change at any time, so ask again every 3 seconds. A dead link stays dead.
    refetchInterval: (query) => (isBadLink(query.state.error) ? false : 3000),
  })

  let content
  if (isBadLink(driver.error)) {
    content = <Notice title={text.badLink} detail={text.askCentre} />
  } else if (driver.data) {
    content = (
      <>
        <Jobs token={token} driver={driver.data} text={text} />
        <p role="status" className="mt-4 text-error">
          {driver.isError && text.offline}
        </p>
      </>
    )
  } else if (driver.errorUpdateCount > 0) {
    content = (
      <>
        <Notice title={text.loadFailed} />
        <button onClick={() => driver.refetch()} disabled={driver.isFetching} className={`${bigButton} mt-4 bg-plum text-paper`}>
          {text.tryAgain}
        </button>
      </>
    )
  } else {
    content = <Notice title={text.loading} />
  }

  return (
    <main lang={language} className="mx-auto max-w-md px-4 py-5">
      {DRIVER_TEXT.hi && (
        <div className="mb-4 flex gap-2">
          {(['hi', 'en'] as const).map((each) => (
            <button
              key={each}
              lang={each}
              aria-pressed={language === each}
              onClick={() => setLanguage(each)}
              className="min-h-12 cursor-pointer rounded border border-ink/30 px-4 aria-pressed:border-plum aria-pressed:bg-sand aria-pressed:font-bold"
            >
              {each === 'hi' ? 'हिन्दी' : 'English'}
            </button>
          ))}
        </div>
      )}
      {content}
      <p className="mt-8 text-sm">{text.mock}</p>
    </main>
  )
}

function Jobs({ token, driver, text }: { token: string; driver: Driver; text: DriverText }) {
  const { balerId, currentDay, today, tomorrow, replanning } = driver
  const queryClient = useQueryClient()
  // Every answer is the whole page, so the screen always shows what the server knows.
  const save = {
    onSuccess: async (page: Driver) => {
      await queryClient.cancelQueries({ queryKey: ['driver', token] })
      queryClient.setQueryData(['driver', token], page)
    },
    onError: () => queryClient.invalidateQueries({ queryKey: ['driver', token] }),
  }
  const tap = useMutation({ mutationFn: (job: { lotId: string; done: boolean }) => tapJob(token, job.lotId, job.done), ...save })
  const breakdown = useMutation({ mutationFn: (days: number) => reportBreakdown(token, days), ...save })
  // Any driver's breakdown stops all taps until the new plan is there.
  const waiting = breakdown.isPending || replanning
  const busy = tap.isPending || waiting
  const error = tap.error ?? breakdown.error

  return (
    <>
      <p className="font-bold">{balerId ? text.baler(balerId) : text.trucks}</p>
      <h1 className="text-3xl leading-tight">{longDate(currentDay, text.locale)}</h1>
      {error && !busy && (
        <p role="alert" className="mt-3 text-error">
          {error.message}
        </p>
      )}

      {waiting && (
        <div role="status" className="mt-4">
          <Working text={text.replanning} />
        </div>
      )}

      <h2 className="mt-5 text-lg font-bold">{text.today}</h2>
      {today.length === 0 && <p>{text.noJobs}</p>}
      <ol className="mt-2 space-y-3">
        {today.map((job) => (
          <TodayJob
            key={job.lotId}
            job={job}
            text={text}
            action={balerId ? text.baled : text.lifted}
            busy={busy}
            saving={tap.isPending && tap.variables.lotId === job.lotId}
            onTap={(done) => tap.mutate({ lotId: job.lotId, done })}
          />
        ))}
      </ol>

      {tomorrow.length > 0 && (
        <>
          <h2 className="mt-6 text-lg font-bold">{text.tomorrow}</h2>
          <ul className="mt-1 divide-y divide-ink/15">
            {tomorrow.map((job) => (
              <li key={job.lotId} className="py-2">
                {text.job(job.lotId, job.village, job.tonnes)}
                {job.buyer && <span className="block text-sm">{text.to(job.buyer)}</span>}
              </li>
            ))}
          </ul>
        </>
      )}

      {balerId && (
        <Breakdown driver={driver} text={text} busy={busy} running={waiting} onSend={(days) => breakdown.mutate(days)} />
      )}
    </>
  )
}

type TodayJobProps = {
  job: Job
  text: DriverText
  action: string
  busy: boolean
  saving: boolean
  onTap: (done: boolean) => void
}

function TodayJob({ job, text, action, busy, saving, onTap }: TodayJobProps) {
  return (
    <li className={`rounded border p-3 ${job.done ? 'border-ink/20 bg-sand' : 'border-ink/40 bg-white'}`}>
      <p className="text-lg font-bold">{text.job(job.lotId, job.village, job.tonnes)}</p>
      {job.buyer && <p>{text.to(job.buyer)}</p>}
      {job.done ? (
        <div className="mt-2 flex items-center justify-between">
          <span role="status" className="flex items-center gap-2 text-xl font-bold">
            <Check aria-hidden="true" /> {text.done}
          </span>
          <button
            disabled={busy}
            onClick={() => onTap(false)}
            className="min-h-12 cursor-pointer px-4 font-bold underline disabled:opacity-60"
          >
            {saving ? '…' : text.undo}
          </button>
        </div>
      ) : (
        <>
          <button
            disabled={busy || !job.canDo}
            onClick={() => onTap(true)}
            className={`${bigButton} mt-2 bg-plum text-paper disabled:opacity-50`}
          >
            {saving ? '…' : action}
          </button>
          {!job.canDo && <p className="mt-1 text-sm">{text.waitForBaler}</p>}
        </>
      )}
    </li>
  )
}

type BreakdownProps = {
  driver: Driver
  text: DriverText
  busy: boolean
  running: boolean
  onSend: (days: number) => void
}

function Breakdown({ driver, text, busy, running, onSend }: BreakdownProps) {
  const [open, setOpen] = useState(false)
  const [days, setDays] = useState(4)
  const { stop } = driver

  if (stop) {
    const last = Math.min(stop.fromDay + stop.days - 1, LAST_DAY)
    return (
      <p role="status" className="mt-8 border-l-4 border-vermilion bg-sand p-3 text-lg font-bold">
        {text.broken(shortDate(stop.fromDay, text.locale), shortDate(last, text.locale))}
      </p>
    )
  }
  if (running) return null
  if (!open) {
    return (
      <button disabled={busy} onClick={() => setOpen(true)} className={`${bigButton} mt-8 border-2 border-vermilion`}>
        {text.broke}
      </button>
    )
  }
  return (
    <fieldset className="mt-8 rounded border-2 border-vermilion p-3">
      <legend className="px-1 text-lg font-bold">{text.howLong}</legend>
      <div className="grid grid-cols-7 gap-1">
        {[1, 2, 3, 4, 5, 6, 7].map((each) => (
          <button
            key={each}
            type="button"
            aria-pressed={each === days}
            aria-label={text.days(each)}
            onClick={() => setDays(each)}
            className="min-h-12 cursor-pointer rounded border border-ink/30 text-lg aria-pressed:border-plum aria-pressed:bg-plum aria-pressed:font-bold aria-pressed:text-paper"
          >
            {each}
          </button>
        ))}
      </div>
      <button onClick={() => onSend(days)} disabled={busy} className={`${bigButton} mt-3 bg-vermilion text-white`}>
        {text.sendBreakdown}: {text.days(days)}
      </button>
      <button onClick={() => setOpen(false)} className="mt-1 min-h-12 w-full cursor-pointer underline">
        {text.cancel}
      </button>
    </fieldset>
  )
}

function Notice({ title, detail }: { title: string; detail?: string }) {
  return (
    <>
      <h1 className="text-2xl">{title}</h1>
      {detail && <p className="mt-2 text-lg">{detail}</p>}
    </>
  )
}

function isBadLink(error: Error | null) {
  return error instanceof ApiError && error.code === 'NOT_FOUND'
}
