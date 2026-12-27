import { useEffect } from 'react'

/** The name in the browser tab. Screen readers also read it when the page changes. */
export function usePageTitle(title: string) {
  useEffect(() => {
    document.title = `${title} | Pakki Tareekh`
  }, [title])
}
