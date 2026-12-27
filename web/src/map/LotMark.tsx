import { memo, type ReactNode } from 'react'
import type { LotState } from './lotState'

/** Each state has its own colour and its own pattern, so colour is never the only sign. */
const LOOKS: Record<LotState, { square: string; pattern?: ReactNode }> = {
  GROWING: { square: 'fill-[#b7d9ae] stroke-[#2e7d4f]' },
  READY: {
    square: 'fill-[#f8e3ab] stroke-soil',
    pattern: <path d="M-4 -3h3 M1 -3h3 M-4 0h3 M1 0h3 M-4 3h3 M1 3h3" className="stroke-soil" />,
  },
  URGENT: { square: 'fill-straw stroke-plum stroke-[2.5]' },
  BALED: {
    square: 'fill-[#f8e3ab] stroke-soil',
    pattern: <path d="M-2 -5h4v4h-4z M-5 1h4v4h-4z M1 1h4v4h-4z" className="fill-soil" />,
  },
  CLEAR: {
    square: 'fill-soil stroke-soil',
    pattern: <path d="M-4 0l3 3l5 -6" className="fill-none stroke-white stroke-2" />,
  },
  MISSED: {
    square: 'fill-[#6f7672] stroke-ink',
    pattern: (
      <>
        <path d="M-7 1L1 -7 M-7 7L7 -7 M-1 7L7 -1" className="stroke-white/35" />
        <path d="M-3.5 -3.5l7 7 M3.5 -3.5l-7 7" className="stroke-white stroke-2" />
      </>
    ),
  },
}

/** One lot, drawn around the point 0, 0. memo skips lots that did not change, so the race stays smooth. */
export const LotMark = memo(function LotMark({ state }: { state: LotState }) {
  const { square, pattern } = LOOKS[state]
  return (
    <>
      <rect x={-7.5} y={-7.5} width={15} height={15} rx={2} className={square} />
      {pattern}
    </>
  )
})
