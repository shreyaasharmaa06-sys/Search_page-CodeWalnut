import SearchIcon from './SearchIcon.jsx';

export default function EmptyState() {
  return (
    <div className="card-body text-center py-5 px-3">
      <div className="text-body-tertiary mb-3">
        <SearchIcon size={32} />
      </div>
      <p className="fw-semibold mb-1">No products match your search.</p>
      <p className="text-body-secondary small mb-0">Try a shorter name or a different category.</p>
    </div>
  );
}
