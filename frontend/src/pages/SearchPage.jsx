import { useState } from 'react';
import ResultsPanel from '../components/ResultsPanel.jsx';
import SearchForm from '../components/SearchForm.jsx';
import { useProductSearch } from '../hooks/useProductSearch.js';

export default function SearchPage({ pageSize, debounceMs }) {
  const [query, setQuery] = useState('');
  const [category, setCategory] = useState('');
  const search = useProductSearch({ query, category, pageSize, debounceMs });

  const changePage = (next) => {
    search.goToPage(next);
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  return (
    <main className="container content-width pb-5">
      <SearchForm query={query} onQueryChange={setQuery} category={category} onCategoryChange={setCategory} />
      <ResultsPanel
        status={search.status}
        data={search.data}
        error={search.error}
        loading={search.loading}
        page={search.page}
        onPageChange={changePage}
      />
    </main>
  );
}
