import { useEffect, useState } from 'react';
import { searchProducts } from '../api/productApi.js';
import { DEBOUNCE_MS, DEFAULT_PAGE_SIZE } from '../constants/search.js';
import { useDebouncedValue } from './useDebouncedValue.js';

export function useProductSearch({ query, category, pageSize = DEFAULT_PAGE_SIZE, debounceMs = DEBOUNCE_MS }) {
  const debouncedQuery = useDebouncedValue(query.trim(), debounceMs);

  // Page is stored together with the search it belongs to. If the query or category changes,
  // the key no longer matches and we're back on page 0 - without an extra request for the old page.
  const searchKey = `${debouncedQuery}|${category}`;
  const [pageState, setPageState] = useState({ key: searchKey, page: 0 });
  const page = pageState.key === searchKey ? pageState.page : 0;
  const goToPage = (next) => setPageState({ key: searchKey, page: next });

  const [result, setResult] = useState({ status: 'loading', data: null, error: null });

  useEffect(() => {
    const controller = new AbortController();
    let ignore = false;
    setResult((prev) => ({ status: 'loading', data: prev.data, error: null }));

    searchProducts({ q: debouncedQuery, category, page, size: pageSize }, controller.signal)
      .then((data) => {
        if (!ignore) setResult({ status: 'success', data, error: null });
      })
      .catch((err) => {
        if (!ignore && err.name !== 'AbortError') {
          setResult({ status: 'error', data: null, error: err.message });
        }
      });

    // abort alone isn't enough - a response can already be on its way, so also ignore it
    return () => {
      ignore = true;
      controller.abort();
    };
  }, [debouncedQuery, category, page, pageSize]);

  return {
    ...result,
    loading: result.status === 'loading',
    page,
    goToPage,
  };
}
