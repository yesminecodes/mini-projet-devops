export default function Stars({ value }) {
  const n = Math.round(value);
  return (
    <span className="stars" role="img" aria-label={`${value} sur 5`}>
      {'★'.repeat(n)}
      <span className="stars__off">{'★'.repeat(5 - n)}</span>
    </span>
  );
}
