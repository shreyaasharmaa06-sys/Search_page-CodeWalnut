import EmptyState from './EmptyState.jsx';
import Pagination from './Pagination.jsx';
import ResultsTable from './ResultsTable.jsx';

function countLabel(total) {
  return `${total.toLocaleString('en-US')} ${total === 1 ? 'product' : 'products'} found`;
}

export default function ResultsPanel({ status, data, error, loading, page, onPageChange }) {
  const items = data?.items ?? [];
  const total = data?.total ?? 0;
  const totalPages = data?.totalPages ?? 0;
  const firstShown = data && items.length > 0 ? data.page * data.size + 1 : 0;
  const lastShown = data ? data.page * data.size + items.length : 0;

  return (
    <section className="card border-0 shadow-sm" aria-label="Search results">
      <div className="card-header bg-white d-flex align-items-center gap-2 py-3 results-status" aria-live="polite">
        {loading && (
          <>
            <span className="spinner-border spinner-border-sm text-primary" aria-hidden="true" />
            <span className="text-body-secondary">Searching…</span>
          </>
        )}
        {status === 'success' && <span className="fw-semibold">{countLabel(total)}</span>}
      </div>

      {status === 'error' && (
        <div className="card-body">
          <div className="alert alert-danger mb-0" role="alert">
            {error}
          </div>
        </div>
      )}

      {loading && !data && (
        <div className="card-body text-center py-5">
          <span className="spinner-border text-primary" aria-hidden="true" />
        </div>
      )}

      {status === 'success' && total === 0 && <EmptyState />}

      {items.length > 0 && <ResultsTable items={items} loading={loading} />}

      {totalPages > 0 && (
        <Pagination
          page={page}
          totalPages={totalPages}
          total={total}
          firstShown={firstShown}
          lastShown={lastShown}
          disabled={loading}
          onPageChange={onPageChange}
        />
      )}
    </section>
  );
}
