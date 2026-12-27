import { type ReactNode, useEffect, useRef } from 'react'
import { Link, useLocation } from 'react-router'
import { CrashScreen } from './CrashScreen'

/** The top bar is on every screen, so the "Mock data" label is too. */
export function Layout({ children }: { children: ReactNode }) {
  const { pathname } = useLocation()
  const page = useRef<HTMLDivElement>(null)
  const lastPath = useRef(pathname)

  // A new page starts at the top, and the next Tab press goes into it. The first page is left alone.
  useEffect(() => {
    if (lastPath.current === pathname) return
    lastPath.current = pathname
    window.scrollTo(0, 0)
    page.current?.focus({ preventScroll: true })
  }, [pathname])

  return (
    <>
      <header className="flex items-center justify-between bg-night px-4 text-white">
        <Link to="/" className="flex min-h-13 items-center text-lg font-bold">
          Pakki Tareekh
        </Link>
        <span className="rounded border border-white px-2 text-sm">Mock data</span>
      </header>
      <div ref={page} tabIndex={-1} className="outline-none">
        {/* The key gives each address a fresh start, so one broken page does not block the others. */}
        <CrashScreen key={pathname}>{children}</CrashScreen>
      </div>
    </>
  )
}
