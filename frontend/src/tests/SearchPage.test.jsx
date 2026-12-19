import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import SearchPage from '../pages/SearchPage.jsx';

const item = (id, name, category = 'TOOLS', priceCents = 10000) => ({ id, name, category, priceCents });

function body(items, { page = 0, size = 20, total = items.length } = {}) {
  return { items, page, size, total, totalPages: total === 0 ? 0 : Math.ceil(total / size) };
}

function httpResponse(json, status = 200) {
  return { ok: status >= 200 && status < 300, status, json: () => Promise.resolve(json) };
}

const respond = (json, status) => Promise.resolve(httpResponse(json, status));

function deferred() {
  let resolve;
  const promise = new Promise((r) => {
    resolve = r;
  });
  return { promise, resolve };
}

const paramsOf = (call) => new URL(call[0], 'http://localhost').searchParams;
const allParams = () => globalThis.fetch.mock.calls.map((call) => paramsOf(call));
const sleep = (ms) => new Promise((r) => setTimeout(r, ms));
const queryInput = () => screen.getByLabelText('Product');

beforeEach(() => {
  vi.stubGlobal('fetch', vi.fn());
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('SearchPage', () => {
  it('shows results with total count, USD prices and page info', async () => {
    fetch.mockImplementation(() => respond(body([item('FIX-001', 'Alpha Drill', 'TOOLS', 10000)])));

    render(<SearchPage />);

    expect(await screen.findByText('Alpha Drill')).toBeInTheDocument();
    expect(screen.getByText('$100.00')).toBeInTheDocument();
    expect(screen.getByText('1 product found')).toBeInTheDocument();
    expect(screen.getByText('Page 1 of 1')).toBeInTheDocument();
    expect(screen.getByText('Showing 1–1 of 1')).toBeInTheDocument();
    expect(screen.getByText('FIX-001')).toBeInTheDocument();
  });

  it('debounces rapid typing into a single request for the final value', async () => {
    fetch.mockImplementation(() => respond(body([])));
    const user = userEvent.setup();

    render(<SearchPage debounceMs={300} />);
    await waitFor(() => expect(fetch).toHaveBeenCalledTimes(1)); // initial load

    await user.type(queryInput(), 'alpha');
    await waitFor(() => expect(fetch).toHaveBeenCalledTimes(2));
    await sleep(400);

    expect(allParams().map((p) => p.get('q'))).toEqual(['', 'alpha']);
  });

  it('ignores a delayed older response so the latest query wins', async () => {
    const slow = deferred();
    fetch.mockImplementation((url) => {
      const q = new URL(url, 'http://localhost').searchParams.get('q');
      if (q === 'al') return slow.promise;
      if (q === 'alpha') return respond(body([item('FIX-007', 'Alpha Notebook', 'OFFICE', 450)]));
      return respond(body([]));
    });
    const user = userEvent.setup();

    render(<SearchPage debounceMs={50} />);
    await user.type(queryInput(), 'al');
    await waitFor(() => expect(allParams().map((p) => p.get('q'))).toContain('al'));

    await user.type(queryInput(), 'pha');
    expect(await screen.findByText('Alpha Notebook')).toBeInTheDocument();

    // old request comes back late
    slow.resolve(httpResponse(body([item('OLD-1', 'Stale Result')])));
    await sleep(50);

    expect(screen.queryByText('Stale Result')).not.toBeInTheDocument();
    expect(screen.getByText('Alpha Notebook')).toBeInTheDocument();
    expect(screen.queryByText('Searching…')).not.toBeInTheDocument();

    const staleCall = fetch.mock.calls.find((call) => paramsOf(call).get('q') === 'al');
    expect(staleCall[1].signal.aborted).toBe(true);
  });

  it('pages through results and resets to the first page when the category changes', async () => {
    fetch.mockImplementation((url) => {
      const page = Number(new URL(url, 'http://localhost').searchParams.get('page'));
      return respond(body([item(`P${page}`, `Product on page ${page}`)], { page, size: 20, total: 45 }));
    });
    const user = userEvent.setup();

    render(<SearchPage />);
    await screen.findByText('Product on page 0');
    expect(screen.getByRole('button', { name: 'Previous' })).toBeDisabled();

    await user.click(screen.getByRole('button', { name: 'Next' }));
    await screen.findByText('Product on page 1');
    expect(screen.getByText('Page 2 of 3')).toBeInTheDocument();
    expect(window.scrollTo).toHaveBeenCalledWith(expect.objectContaining({ top: 0 }));

    await user.selectOptions(screen.getByLabelText('Category'), 'OFFICE');
    await screen.findByText('Product on page 0');
    expect(screen.getByText('Page 1 of 3')).toBeInTheDocument();

    const officePages = allParams()
      .filter((p) => p.get('category') === 'OFFICE')
      .map((p) => p.get('page'));
    expect(officePages).toEqual(['0']);
  });

  it('shows a clear empty state when nothing matches', async () => {
    fetch.mockImplementation(() => respond(body([])));

    render(<SearchPage />);

    expect(await screen.findByText('No products match your search.')).toBeInTheDocument();
    expect(screen.getByText('0 products found')).toBeInTheDocument();
  });

  it('shows the API error message when the server rejects the request', async () => {
    fetch.mockImplementation(() =>
      respond({ status: 400, error: 'Bad Request', message: 'q must be at most 80 characters' }, 400),
    );

    render(<SearchPage />);

    expect(await screen.findByRole('alert')).toHaveTextContent('q must be at most 80 characters');
  });

  it('shows a visible error when the server cannot be reached', async () => {
    fetch.mockImplementation(() => Promise.reject(new TypeError('Failed to fetch')));

    render(<SearchPage />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Could not reach the search service');
  });
});
