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
  /** The API answers in English, so Hindi has its own lines. */
  error: (code: string | null, message: string) => string
}

export const DRIVER_TEXT: Record<Language, DriverText> = {
  hi: {
    locale: 'hi-IN',
    baler: (id) => `बेलर ${id}`,
    trucks: 'सभी ट्रक',
    today: 'आज',
    tomorrow: 'कल',
    noJobs: 'कोई काम नहीं है।',
    job: (id, village, tonnes) => `लॉट ${id}, ${village}, ${tonnes} टन`,
    to: (buyer) => `यहाँ ले जाएँ: ${buyer}`,
    baled: 'गाँठें बन गईं',
    lifted: 'पराली उठा ली',
    done: 'हो गया',
    undo: 'वापस लें',
    waitForBaler: 'यहाँ बेलर का काम अभी बाकी है।',
    broke: 'मेरी मशीन खराब हो गई',
    howLong: 'कितने दिन के लिए?',
    days: (count) => `${count} दिन`,
    sendBreakdown: 'मेरी मशीन रोकें',
    cancel: 'रद्द करें',
    replanning: 'नई योजना बन रही है। इसमें कुछ सेकंड लगेंगे।',
    broken: (from, to) => (from === to ? `आपकी मशीन ${from} को बंद है।` : `आपकी मशीन ${from} से ${to} तक बंद है।`),
    mock: 'यह नमूना डेटा है।',
    loading: 'आपका काम आ रहा है…',
    loadFailed: 'काम की सूची नहीं मिल पाई। अपना इंटरनेट जाँचें।',
    tryAgain: 'फिर से कोशिश करें',
    badLink: 'यह लिंक अब काम नहीं करता।',
    askCentre: 'केंद्र से नया लिंक माँगें।',
    offline: 'इंटरनेट नहीं है। यह पिछली बार मिली सूची है।',
    error: (code) =>
      code === 'PLAN_FAILED' ? 'नई योजना नहीं मिली। पुरानी योजना ही चलेगी।' : 'यह नहीं हो सका। फिर से कोशिश करें।',
  },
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
    error: (_code, message) => message,
  },
}
