import { motion } from 'motion/react'

/** Lands on a date that holds after a repair. */
export function Stamp({ text, large = false, delay = 0 }: { text: string; large?: boolean; delay?: number }) {
  return (
    <motion.span
      initial={{ scale: 2.4, rotate: -20, opacity: 0 }}
      animate={{ scale: 1, rotate: -6, opacity: 1 }}
      transition={{ type: 'spring', duration: 0.45, bounce: 0.2, delay }}
      className={`inline-block rounded border-peacock bg-white/85 font-bold text-peacock ${
        large ? 'border-4 px-4 py-1 text-2xl' : 'border-2 px-2 text-sm'
      }`}
    >
      {text}
    </motion.span>
  )
}
