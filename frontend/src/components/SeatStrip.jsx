// One square per seat in a department: filled = taken, amber = the seat this
// employee is about to take, outline = free.
export default function SeatStrip({ taken, capacity, pending = 0 }) {
  const seats = Array.from({ length: capacity }, (_, i) =>
    i < taken ? 'taken' : i < taken + pending ? 'pending' : 'free',
  )
  return (
    <div className="seats" role="img" aria-label={`${taken} of ${capacity} seats taken`}>
      {seats.map((state, i) => (
        <span key={i} className={`seat seat-${state}`} />
      ))}
    </div>
  )
}
