import type { EarlyNo } from '../api/types'

export type Language = 'hi' | 'en'

type Text = {
  /** For dates, in the browser's own calendar words. */
  locale: string
  title: string
  lot: (id: string, village: string, tonnes: number) => string
  /** The day the season is on. Left out in Hindi until its wording is checked. */
  today?: (date: string) => string
  date: string
  /** For a date that is not firm yet. */
  kacchi: { title: string; tested: (percent: number) => string }
  balerComes: string
  truckComes: string
  held: string
  moved: string
  stamp: string
  earlyNo: string
  reasons: Record<EarlyNo, string>
  alternative: string
  mock: string
  loading: string
  loadFailed: string
  tryAgain: string
  badLink: string
  askCentre: string
  offline: string
}

export const FARMER_TEXT: Record<Language, Text> = {
  hi: {
    locale: 'hi-IN',
    title: 'पक्की तारीख',
    lot: (id, village, tonnes) => `लॉट ${id}, ${village}, ${tonnes} टन`,
    date: 'आपका खेत इस तारीख तक खाली हो जाएगा।',
    kacchi: {
      title: 'यह तारीख अभी पक्की नहीं है। यह बदल सकती है।',
      tested: (percent) => `हमारे अनुमान से, इस तारीख तक आपका खेत खाली होने की संभावना 100 में से ${percent} है।`,
    },
    balerComes: 'बेलर आएगा',
    truckComes: 'ट्रक आएगा',
    held: 'आपकी तारीख नहीं बदली है।',
    moved: 'आपकी तारीख बदल गई है।',
    stamp: 'पक्की तारीख',
    earlyNo: 'हम इस बार समय पर पराली नहीं उठा सकते।',
    reasons: {
      NO_BALER: 'आपकी बुवाई की तारीख से पहले कोई बेलर खाली नहीं है।',
      NO_TRUCK: 'आपकी बुवाई की तारीख से पहले कोई ट्रक खाली नहीं है।',
      BUYER_FULL: 'आपकी बुवाई की तारीख से पहले खरीदार इससे ज़्यादा पराली नहीं ले सकते।',
      NO_TIME: 'आपकी बुवाई की तारीख से पहले पर्याप्त समय नहीं है।',
    },
    alternative: 'आज ही केंद्र से सुपर सीडर के बारे में पूछें।',
    mock: 'यह नमूना डेटा है।',
    loading: 'आपकी तारीख आ रही है…',
    loadFailed: 'तारीख नहीं मिल पाई। अपना इंटरनेट जाँचें।',
    tryAgain: 'फिर से कोशिश करें',
    badLink: 'यह लिंक अब काम नहीं करता।',
    askCentre: 'केंद्र से नया लिंक माँगें।',
    offline: 'इंटरनेट नहीं है। यह पिछली बार मिली तारीख है।',
  },
  en: {
    locale: 'en-IN',
    title: 'Your date',
    lot: (id, village, tonnes) => `Lot ${id}, ${village}, ${tonnes} t`,
    today: (date) => `Today is ${date}.`,
    date: 'Your field will be empty by this date.',
    kacchi: {
      title: 'This date is not firm yet. It can change.',
      tested: (percent) => `By our estimate, the chance that your field is empty by this date is ${percent} in 100.`,
    },
    balerComes: 'Baler comes',
    truckComes: 'Truck comes',
    held: 'Your date did not change.',
    moved: 'Your date changed.',
    stamp: 'Date holds',
    earlyNo: 'We cannot remove the straw in time this season.',
    reasons: {
      NO_BALER: 'No baler is free before your sowing date.',
      NO_TRUCK: 'No truck is free before your sowing date.',
      BUYER_FULL: 'The buyers cannot take more straw before your sowing date.',
      NO_TIME: 'There is not enough time before your sowing date.',
    },
    alternative: 'Ask your centre about a Super Seeder today.',
    mock: 'This is mock data.',
    loading: 'Getting your date…',
    loadFailed: 'We could not get your date. Check your connection.',
    tryAgain: 'Try again',
    badLink: 'This link does not work any more.',
    askCentre: 'Ask your centre for a new link.',
    offline: 'No connection. This is the last date we received.',
  },
}
