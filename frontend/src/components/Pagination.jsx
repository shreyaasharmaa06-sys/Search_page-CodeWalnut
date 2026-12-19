const fmt = (n) => n.toLocaleString('en-US');

// page is zero-based
export default function Pagination({ page, totalPages, total, firstShown, lastShown, disabled, onPageChange }) {
  return (
    <div className="card-footer bg-white d-flex flex-column flex-sm-row justify-content-between align-items-center gap-2 py-3">
      <span className="small text-body-secondary">
        {firstShown > 0 ? `Showing ${fmt(firstShown)}–${fmt(lastShown)} of ${fmt(total)}` : ''}
      </span>
      <nav aria-label="Search result pages" className="d-flex align-items-center gap-2">
        <button
          type="button"
          className="btn btn-sm btn-outline-secondary"
          disabled={disabled || page === 0}
          onClick={() => onPageChange(page - 1)}
        >
          <span aria-hidden="true">‹ </span>Previous
        </button>
        <span className="small px-2 text-nowrap fw-medium">
          Page {page + 1} of {totalPages}
        </span>
        <button
          type="button"
          className="btn btn-sm btn-primary"
          disabled={disabled || page + 1 >= totalPages}
          onClick={() => onPageChange(page + 1)}
        >
          Next<span aria-hidden="true"> ›</span>
        </button>
      </nav>
    </div>
  );
}
