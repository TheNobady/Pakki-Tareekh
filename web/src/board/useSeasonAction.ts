import { useMutation, useQueryClient } from '@tanstack/react-query'
import type { Season } from '../api/types'

/** Runs one step of the season. The API answers with the whole season, so the board always shows one truth. */
export function useSeasonAction(seasonId: string, action: () => Promise<Season>, onDone?: (season: Season) => void) {
  const queryClient = useQueryClient()
  return useMutation({
    mutationFn: action,
    onSuccess: (season) => {
      queryClient.setQueryData(['season', seasonId], season)
      onDone?.(season)
    },
    // The season may have changed in another tab, or be gone. Load it again to show what is true now.
    onError: () => queryClient.invalidateQueries({ queryKey: ['season', seasonId] }),
  })
}
