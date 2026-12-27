import { useQuery, useQueryClient } from '@tanstack/react-query'
import { createSeason, getSeason, giveDates, makePlans } from '../api/client'
import type { Season } from '../api/types'

/** Opens a season without asking, then plans it and gives the dates. The fields can be shown before that is done. */
export function useFrontSeason() {
  const queryClient = useQueryClient()
  const keep = (season: Season) => queryClient.setQueryData(['season', season.id], season)

  const created = useQuery({
    queryKey: ['front'],
    queryFn: async () => {
      const season = await createSeason('TIGHT')
      keep(season)
      return season
    },
  })
  const id = created.data?.id
  const prepared = useQuery({
    queryKey: ['front', id],
    enabled: id !== undefined,
    // It asks for the state first, so "Try again" carries on from the step that failed.
    queryFn: async () => {
      let season = await getSeason(id!)
      if (season.state === 'DRAFT') season = await makePlans(id!)
      if (season.state === 'PLANNED') season = await giveDates(id!)
      keep(season)
      return season.id
    },
  })
  // Every later change, such as a stopped baler, is written here.
  const season = useQuery({ queryKey: ['season', id], queryFn: () => getSeason(id!), enabled: id !== undefined })

  const failed = created.error ? created : prepared.error ? prepared : season.error ? season : null
  return {
    season: season.data ?? created.data,
    error: failed?.error ?? null,
    retry: () => (failed === season ? startAgain() : failed?.refetch()),
    retrying: created.isFetching || prepared.isFetching,
    startAgain,
  }

  function startAgain() {
    return queryClient.resetQueries({ queryKey: ['front'], exact: true })
  }
}
