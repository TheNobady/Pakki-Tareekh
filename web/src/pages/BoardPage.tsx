import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError, getSeason } from '../api/client'
import type { PlanKind, Season } from '../api/types'
import { DayStrip } from '../board/DayStrip'
import { LotList } from '../board/LotList'
import { PlanPanel } from '../board/PlanPanel'
import { lotState } from '../map/lotState'
import { MapLegend } from '../map/MapLegend'
import { SeasonMap } from '../map/SeasonMap'
import { mainButton } from '../ui/buttonStyle'
import { Message } from '../ui/Message'

export function BoardPage() {
  const { id = '' } = useParams()
  const season = useQuery({ queryKey: ['season', id], queryFn: () => getSeason(id) })

  // This comes first, because an open board can lose its season when the server restarts.
  if (season.error instanceof ApiError && season.error.code === 'NOT_FOUND') {
    return (
      <Message title="This season does not exist">
        <p>Mock seasons are cleared when the server restarts. Open a new one to continue.</p>
        <Link to="/" className={mainButton}>
          Open a new season
        </Link>
      </Message>
    )
  }
  if (season.data) {
    return <Board season={season.data} />
  }
  // While "Try again" runs, the error stays and the button shows that something is happening.
  if (season.error) {
    return (
      <Message title="The season could not be loaded">
        <p role="alert">{season.error.message}</p>
        <button className={mainButton} disabled={season.isFetching} onClick={() => season.refetch()}>
          {season.isFetching ? 'Trying again…' : 'Try again'}
        </button>
      </Message>
    )
  }
  return <Message title="Loading the season…" />
}

function Board({ season }: { season: Season }) {
  const [selected, setSelected] = useState<PlanKind>('OURS')
  const [day, setDay] = useState(0)
  const [selectedLot, setSelectedLot] = useState<string | null>(null)
  // Before there is a plan, the map shows what happens if no machine comes.
  const plan = season.plans.find((each) => each.kind === selected)
  const { lots, balers, trucks, buyers } = season.data
  const states = lots.map((lot) =>
    lotState(
      lot,
      plan?.lots.find((each) => each.lotId === lot.id),
      day,
    ),
  )
  const tonnes = lots.reduce((sum, lot) => sum + lot.tonnes, 0)
  const facts = [
    ['Straw lots', lots.length],
    ['Straw in the fields', `${tonnes.toLocaleString('en-IN')} t`],
    ['Balers', balers.length],
    ['Trucks', trucks],
    ['Buyers', buyers.length],
  ]
  return (
    <main className="mx-auto grid max-w-7xl gap-6 px-4 py-6 lg:grid-cols-[1fr_22rem]">
      <div className="space-y-4">
        <SeasonMap data={season.data} states={states} selectedLot={selectedLot} />
        <DayStrip day={day} onChange={setDay} />
        <MapLegend states={states} />
      </div>
      <section>
        <h1 className="text-2xl font-bold text-night">Mock season</h1>
        <div className="mt-4">
          <PlanPanel season={season} selected={selected} onSelect={setSelected} />
        </div>
        <div className="mt-6">
          <LotList
            data={season.data}
            plan={plan}
            states={states}
            selectedLot={selectedLot}
            onSelect={setSelectedLot}
          />
        </div>
        <dl className="mt-6 divide-y divide-ink/15">
          {facts.map(([name, value]) => (
            <div key={name} className="flex justify-between py-2">
              <dt>{name}</dt>
              <dd className="font-bold">{value}</dd>
            </div>
          ))}
        </dl>
      </section>
    </main>
  )
}
