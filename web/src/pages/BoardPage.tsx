import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { ApiError, getSeason } from '../api/client'
import type { Season } from '../api/types'
import { mainButton } from '../ui/buttonStyle'
import { Message } from '../ui/Message'

export function BoardPage() {
  const { id = '' } = useParams()
  const season = useQuery({ queryKey: ['season', id], queryFn: () => getSeason(id) })

  if (season.data) {
    return <Board season={season.data} />
  }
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
  const { lots, balers, trucks, buyers } = season.data
  const tonnes = lots.reduce((sum, lot) => sum + lot.tonnes, 0)
  const facts = [
    ['Straw lots', lots.length],
    ['Straw in the fields', `${tonnes.toLocaleString('en-IN')} t`],
    ['Balers', balers.length],
    ['Trucks', trucks],
    ['Buyers', buyers.length],
  ]
  return (
    <main className="mx-auto max-w-5xl px-4 py-8">
      <h1 className="text-2xl font-bold text-night">Mock season</h1>
      <dl className="mt-4 flex flex-wrap gap-x-10 gap-y-4">
        {facts.map(([name, value]) => (
          <div key={name}>
            <dt>{name}</dt>
            <dd className="text-2xl font-bold">{value}</dd>
          </div>
        ))}
      </dl>
    </main>
  )
}
