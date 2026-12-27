/** Shows that the solver is busy. We can't know how much is left, so the bar only moves. */
export function Working({ text }: { text: string }) {
  return (
    <>
      <p>{text}</p>
      <div className="mt-2 h-1.5 overflow-hidden rounded bg-sand" aria-hidden="true">
        <div className="h-full w-1/3 animate-working rounded bg-aubergine motion-reduce:w-full motion-reduce:animate-none" />
      </div>
    </>
  )
}
