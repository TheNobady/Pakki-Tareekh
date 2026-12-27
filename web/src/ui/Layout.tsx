import type { ReactNode } from 'react'
import { Link } from 'react-router'

/** The top bar is on every screen, so the "Mock data" label is too. */
export function Layout({ children }: { children: ReactNode }) {
  return (
    <>
      <header className="flex items-center justify-between bg-night px-4 text-white">
        <Link to="/" className="flex min-h-13 items-center text-lg font-bold">
          Pakki Tareekh
        </Link>
        <span className="rounded border border-white px-2 text-sm">Mock data</span>
      </header>
      {children}
    </>
  )
}
