import type { ReactNode } from 'react'
import { usePageTitle } from './usePageTitle'

/** A full-page message: loading, an error, or something missing. */
export function Message({ title, children }: { title: string; children?: ReactNode }) {
  usePageTitle(title)
  return (
    <main className="mx-auto max-w-2xl px-4 py-16">
      <h1 className="text-2xl font-bold text-night">{title}</h1>
      <div className="mt-4 space-y-4">{children}</div>
    </main>
  )
}
