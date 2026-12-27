import { useQuery } from '@tanstack/react-query'
import { Tractor, Truck } from 'lucide-react'
import { useState } from 'react'
import { useParams } from 'react-router'
import { ApiError, getFarmer } from '../api/client'
import type { Farmer } from '../api/types'
import { longDate } from '../dates'
import { FARMER_TEXT, type Language } from '../farmer/farmerText'
import { mainButton } from '../ui/buttonStyle'
import { CalendarPage } from '../ui/CalendarPage'

const LANGUAGES: { language: Language; name: string }[] = [
  { language: 'hi', name: 'हिन्दी' },
  { language: 'en', name: 'English' },
]

export function FarmerPage() {
  const { token = '' } = useParams()
  const [language, setLanguage] = useState<Language>('hi')
  const text = FARMER_TEXT[language]
  const farmer = useQuery({
    queryKey: ['farmer', token],
    queryFn: () => getFarmer(token),
    // The date can change when a baler stops, so ask again every 3 seconds. A dead link stays dead.
    refetchInterval: (query) => (isBadLink(query.state.error) ? false : 3000),
  })

  let content
  if (isBadLink(farmer.error)) {
    content = <Notice title={text.badLink} detail={text.askCentre} />
  } else if (farmer.data) {
    content = (
      <>
        <FarmerDate farmer={farmer.data} language={language} />
        <p role="status" className="mt-6 text-ember">
          {farmer.isError && text.offline}
        </p>
      </>
    )
  } else if (farmer.isError) {
    content = (
      <>
        <Notice title={text.loadFailed} />
        <button className={`${mainButton} mt-4`} onClick={() => farmer.refetch()}>
          {text.tryAgain}
        </button>
      </>
    )
  } else {
    content = <Notice title={text.loading} />
  }

  return (
    <main lang={language} className="mx-auto max-w-md px-4 py-6">
      <div className="mb-6 flex gap-2">
        {LANGUAGES.map((each) => (
          <button
            key={each.language}
            lang={each.language}
            aria-pressed={language === each.language}
            onClick={() => setLanguage(each.language)}
            className="min-h-11 cursor-pointer rounded border border-ink/30 px-4 aria-pressed:border-leaf aria-pressed:bg-mist aria-pressed:font-bold"
          >
            {each.name}
          </button>
        ))}
      </div>
      {content}
      <p className="mt-8 text-sm">{text.mock}</p>
    </main>
  )
}

function FarmerDate({ farmer, language }: { farmer: Farmer; language: Language }) {
  const text = FARMER_TEXT[language]
  const lot = <p>{text.lot(farmer.lotId, farmer.village, farmer.tonnes)}</p>

  if (farmer.clearByDay === null) {
    return (
      <>
        {lot}
        <div className="mt-3">
          <Notice title={text.earlyNo} detail={farmer.earlyNo ? text.reasons[farmer.earlyNo] : undefined} />
        </div>
        <p className="mt-5 rounded border-l-4 border-leaf bg-mist p-4 text-xl font-bold">{text.alternative}</p>
      </>
    )
  }

  const steps = [
    { name: text.balerComes, day: farmer.baleDay, icon: Tractor },
    { name: text.truckComes, day: farmer.liftDay, icon: Truck },
  ]
  return (
    <>
      {lot}
      <div className="mt-3 flex justify-center">
        <CalendarPage day={farmer.clearByDay} locale={text.locale} />
      </div>
      <h1 className="mt-5 text-center text-2xl font-bold text-night">{text.date}</h1>
      <ol className="mt-6 divide-y divide-ink/15 border-y border-ink/15">
        {steps.map(
          ({ name, day, icon: Icon }) =>
            day !== null && (
              <li key={name} className="flex items-center gap-4 py-3">
                <Icon className="shrink-0 text-leaf" aria-hidden="true" />
                <span>
                  <span className="block text-lg font-bold">{name}</span>
                  {longDate(day, text.locale)}
                </span>
              </li>
            ),
        )}
      </ol>
    </>
  )
}

function Notice({ title, detail }: { title: string; detail?: string }) {
  return (
    <>
      <h1 className="text-2xl font-bold text-night">{title}</h1>
      {detail && <p className="mt-2 text-lg">{detail}</p>}
    </>
  )
}

function isBadLink(error: Error | null) {
  return error instanceof ApiError && error.code === 'NOT_FOUND'
}
