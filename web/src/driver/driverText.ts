import type { Language } from '../farmer/farmerText'

export type DriverText = {
  locale: string
  baler: (id: string) => string
  trucks: string
  today: string
  tomorrow: string
  noJobs: string
  job: (id: string, village: string, tonnes: number) => string
  to: (buyer: string) => string
  baled: string
  lifted: string
  done: string
  undo: string
  waitForBaler: string
  broke: string
  howLong: string
  days: (count: number) => string
  sendBreakdown: string
  cancel: string
  replanning: string
  broken: (from: string, to: string) => string
  mock: string
  loading: string
  loadFailed: string
  tryAgain: string
  badLink: string
  askCentre: string
  offline: string
}

/** Hindi is added here once its wording is checked. Until then the page is in English and has no language buttons. */
export const DRIVER_TEXT: Partial<Record<Language, DriverText>> & { en: DriverText } = {
  en: {
    locale: 'en-IN',
    baler: (id) => `Baler ${id}`,
    trucks: 'All trucks',
    today: 'Today',
    tomorrow: 'Tomorrow',
    noJobs: 'No jobs.',
    job: (id, village, tonnes) => `Lot ${id}, ${village}, ${tonnes} t`,
    to: (buyer) => `To the ${buyer.toLowerCase()}`,
    baled: 'Baled',
    lifted: 'Lifted',
    done: 'Done',
    undo: 'Undo',
    waitForBaler: 'The baler is not done here yet.',
    broke: 'My machine broke',
    howLong: 'For how many days?',
    days: (count) => (count === 1 ? '1 day' : `${count} days`),
    sendBreakdown: 'Stop my machine',
    cancel: 'Cancel',
    replanning: 'Re-planning the block. This takes a few seconds.',
    broken: (from, to) => (from === to ? `Your machine is stopped on ${from}.` : `Your machine is stopped from ${from} to ${to}.`),
    mock: 'This is mock data.',
    loading: 'Getting your jobs…',
    loadFailed: 'We could not get your jobs. Check your connection.',
    tryAgain: 'Try again',
    badLink: 'This link does not work any more.',
    askCentre: 'Ask your centre for a new link.',
    offline: 'No connection. These are the last jobs we received.',
  },
}
