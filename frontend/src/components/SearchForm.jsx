import { CATEGORIES, MAX_QUERY_LENGTH } from '../constants/search.js';
import SearchIcon from './SearchIcon.jsx';

export default function SearchForm({ query, onQueryChange, category, onCategoryChange }) {
  return (
    <section className="card border-0 shadow-sm mb-4">
      <div className="card-body p-3 p-md-4">
        <form role="search" className="row g-3" onSubmit={(e) => e.preventDefault()}>
          <div className="col-12 col-md-8">
            <label htmlFor="search-query" className="form-label fw-semibold small">
              Product
            </label>
            <div className="input-group">
              <span className="input-group-text bg-white search-icon">
                <SearchIcon />
              </span>
              <input
                id="search-query"
                type="search"
                className="form-control border-start-0"
                value={query}
                maxLength={MAX_QUERY_LENGTH}
                autoComplete="off"
                placeholder="e.g. alpha"
                onChange={(e) => onQueryChange(e.target.value)}
              />
            </div>
          </div>
          <div className="col-12 col-md-4">
            <label htmlFor="search-category" className="form-label fw-semibold small">
              Category
            </label>
            <select
              id="search-category"
              className="form-select"
              value={category}
              onChange={(e) => onCategoryChange(e.target.value)}
            >
              <option value="">All categories</option>
              {CATEGORIES.map((c) => (
                <option key={c.value} value={c.value}>
                  {c.label}
                </option>
              ))}
            </select>
          </div>
        </form>
      </div>
    </section>
  );
}
