import { useQuery } from '@tanstack/react-query'
import type { ReactNode } from 'react'
import { Link, useParams } from 'react-router'
import { ApiError, getSeason } from '../api/client'
import type { Season } from '../api/types'
import { ActionButton } from './ActionButton'
import { mainButton } from './buttonStyle'
import { Message } from './Message'

/** Loads the season in the address, and shows a clear screen when that does not work. */
export function SeasonLoader({ children }: { children: (season: Season) => ReactNode }) {
  const { id = '' } = useParams()
  const season = useQuery({
    queryKey: ['season', id],
    queryFn: () => getSeason(id),
    // Once there are dates, drivers can change the season from their phones. Before that, only this page can.
    refetchInterval: (query) => (query.state.data?.state === 'ISSUED' && !isGone(query.state.error) ? 3000 : false),
  })

  // This comes first, because an open board can lose its season when the server restarts.
  if (isGone(season.error)) {
    return (
      <Message title="This season does not exist">
        <p>Mock seasons are cleared when the server restarts. Open a new one to continue.</p>
        <Link to="/new" className={mainButton}>
          Open a new season
        </Link>
      </Message>
    )
  }
  if (season.data) {
    return children(season.data)
  }
  // While "Try again" runs, season.error is empty. The count keeps this screen and its button in place.
  if (season.errorUpdateCount > 0) {
    return (
      <Message title="The season could not be loaded">
        <p role="alert">{season.error?.message ?? 'Asking the server again.'}</p>
        <ActionButton busy={season.isFetching} onClick={() => season.refetch()}>
          {season.isFetching ? 'Trying again…' : 'Try again'}
        </ActionButton>
      </Message>
    )
  }
  return <Message title="Loading the season…" />
}

function isGone(error: Error | null) {
  return error instanceof ApiError && error.code === 'NOT_FOUND'
}
