export class ApiError extends Error {
  constructor(message, status) {
    super(message);
    this.name = 'ApiError';
    this.status = status;
  }
}

export async function searchProducts({ q, category, page, size }, signal) {
  const params = new URLSearchParams({ q, category, page: String(page), size: String(size) });
  let response;
  try {
    response = await fetch(`/api/products/search?${params}`, {
      signal,
      headers: { Accept: 'application/json' },
    });
  } catch (err) {
    if (err.name === 'AbortError') throw err;
    throw new ApiError('Could not reach the search service. Please try again.', 0);
  }

  if (!response.ok) {
    let message = `Search failed (HTTP ${response.status}).`;
    try {
      const body = await response.json();
      if (body && body.message) message = body.message;
    } catch {
      // not JSON, keep the default message
    }
    throw new ApiError(message, response.status);
  }
  return response.json();
}
