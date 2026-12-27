import type { ReactNode } from 'react'
import { mainButton } from './buttonStyle'

type Props = { busy: boolean; onClick: () => void; className?: string; children: ReactNode }

/**
 * A main button that runs a request. While it runs, clicks do nothing.
 * It uses aria-disabled, because the browser takes keyboard focus away from a button that is really disabled.
 */
export function ActionButton({ busy, onClick, className = '', children }: Props) {
  return (
    <button
      aria-disabled={busy}
      onClick={() => {
        if (!busy) onClick()
      }}
      className={`${mainButton} ${className}`}
    >
      {children}
    </button>
  )
}
