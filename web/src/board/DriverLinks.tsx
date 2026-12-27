import { QRCodeSVG } from 'qrcode.react'
import { useState } from 'react'
import type { DriverLink } from '../api/types'

const nameOf = (link: DriverLink) => (link.balerId ? `Baler ${link.balerId}` : 'All trucks')

/** The secret link of each driver. Choose one to see its QR code. */
export function DriverLinks({ links }: { links: DriverLink[] }) {
  const [chosen, setChosen] = useState<string | null>(null)
  const link = links.find((each) => each.token === chosen)
  const path = link && `/d/${link.token}`
  return (
    <section className="rounded border border-ink/30 p-4">
      <h2 className="font-bold">Driver pages</h2>
      <div className="mt-2 flex flex-wrap gap-2">
        {links.map((each) => (
          <button
            key={each.token}
            aria-pressed={each.token === chosen}
            onClick={() => setChosen(each.token === chosen ? null : each.token)}
            className="min-h-11 cursor-pointer rounded border border-ink/30 px-4 aria-pressed:border-plum aria-pressed:bg-sand aria-pressed:font-bold"
          >
            {nameOf(each)}
          </button>
        ))}
      </div>
      {link && path && (
        <div className="mt-3 text-center">
          <QRCodeSVG
            value={window.location.origin + path}
            size={200}
            marginSize={2}
            title={`QR code for ${nameOf(link)}`}
            className="mx-auto h-auto w-full max-w-52"
          />
          <a href={path} target="_blank" rel="noreferrer" className="inline-flex min-h-11 items-center underline">
            Open the page in a new tab
          </a>
        </div>
      )}
    </section>
  )
}
