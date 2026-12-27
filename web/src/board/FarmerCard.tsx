import { QRCodeSVG } from 'qrcode.react'
import type { Lot, LotDate } from '../api/types'
import { longDate } from '../dates'
import { FARMER_TEXT } from '../farmer/farmerText'
import { Stamp } from '../ui/Stamp'
import { changeText, firmText } from './lotText'

/** What one farmer was told, and the way to open that farmer's page on a phone. */
export function FarmerCard({ lot, date }: { lot: Lot; date: LotDate }) {
  const path = `/f/${date.token}`
  return (
    <section className="rounded border border-ink/30 p-4">
      <h2 className="font-bold">
        Farmer of {lot.id}, {lot.village}
      </h2>
      {date.clearByDay !== null ? (
        <p>
          Field empty by <b>{longDate(date.clearByDay)}</b>
          <br />
          {firmText(date)}.
        </p>
      ) : (
        <p>
          <b>Early no.</b> {date.earlyNo && FARMER_TEXT.en.reasons[date.earlyNo]}
        </p>
      )}
      {date.status === 'HELD' ? <Stamp text={changeText(date)} /> : changeText(date) && <p>{changeText(date)}.</p>}
      {/* The QR code needs the full address. A phone only knows what it scans. */}
      <QRCodeSVG
        value={window.location.origin + path}
        size={200}
        marginSize={2}
        title={`QR code for the farmer of ${lot.id}`}
        className="mx-auto mt-3 h-auto w-full max-w-52"
      />
      <p className="text-center text-sm">Scan it to open this farmer's page.</p>
      <a
        href={path}
        target="_blank"
        rel="noreferrer"
        className="flex min-h-11 items-center justify-center text-center underline"
      >
        Open the page in a new tab
      </a>
    </section>
  )
}
