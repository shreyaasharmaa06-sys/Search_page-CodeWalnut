# Product Search

A small Spring Boot search API (`backend/`) and a React + Bootstrap search page (`frontend/`), built to the
**search requirements** of the Greenfield product search spec (sections 3, 4 "Search", 5 and 6).
As requested, login/JWT, admin hide/unhide and deployment are out of scope, so the search endpoint is public.

## Prerequisites

- Java 17+
- Maven 3.9+
- Node 18+ (tested with Node 24)
- MongoDB 7: via Docker (`docker compose`) or a local install
- Docker, for the MongoDB integration tests (they are skipped automatically without Docker)

## Run it

Each step starts from the repository root, in its own terminal:

```bash
# Terminal 1: MongoDB (or point MONGODB_URI at your own instance)
docker compose up -d

# Terminal 2: API on http://localhost:8080
cd backend && mvn spring-boot:run

# Terminal 3: UI on http://localhost:5173 (calls /api through the Vite proxy)
cd frontend && npm install && npm run dev
```

On first start the API creates the indexes and seeds **50,007 products**: the 7 spec fixtures (`FIX-001` to `FIX-007`)
plus 50,000 generated `Item NNNNN` rows. Seeding only happens when the collection is empty.
To reseed, run `docker compose down -v`.

Try it:

```bash
curl "http://localhost:8080/api/products/search?q=alpha&category=TOOLS&page=0&size=2"
```

## Run the tests

From the repository root:

```bash
(cd backend && mvn test)     # unit + controller tests, plus Mongo integration tests if Docker is running
(cd frontend && npm test)    # Vitest + React Testing Library
```

| Test | What it covers |
|---|---|
| `SearchQueryParserTest` | Trim/lowercase, defaults, 80-char limit, case-sensitive category, page 0–1000, size 1–100, non-numeric values |
| `SearchTextTest` | Regex-free prefix range (`a+b`, `.*` stay literal) and edge cases |
| `ProductSearchControllerTest` | Invalid input returns HTTP 400 with a JSON message (never 500), response shape, no internal fields |
| `ProductSearchIntegrationTest` | Real MongoDB (Testcontainers). Spec checks A3–A7: ordering, literal `A+B` / `.*`, category filter, paging incl. out-of-range page, hidden product excluded. A8: `explain()` shows `IXSCAN`, with no `COLLSCAN` and no in-memory `SORT` |
| `frontend/src/tests/SearchPage.test.jsx` | Results/price/total, debounce (one request for rapid typing), a delayed older response cannot overwrite the latest one, page resets on filter change, empty state, API and network errors |
| `frontend/src/tests/formatPrice.test.js` | Cents to USD formatting |

## Frontend structure

```
frontend/src/
├── api/          productApi.js: fetch wrapper for /api/products/search, ApiError
├── components/   presentational pieces: SearchForm, ResultsPanel, ResultsTable, Pagination, EmptyState, ...
├── constants/    categories and limits shared with the API contract
├── hooks/        useProductSearch (debounce, paging, stale-response guard), useDebouncedValue
├── pages/        SearchPage: wires the hook to the components
├── styles/       small CSS on top of Bootstrap
├── tests/        Vitest + React Testing Library
├── utils/        formatPrice
├── App.jsx
└── main.jsx
```

All search behaviour lives in `useProductSearch`; components only render the props they are given.

## API

`GET /api/products/search?q=&category=&page=0&size=20`

| Param | Rules |
|---|---|
| `q` | Trimmed, lowercased (`Locale.ROOT`), at most 80 characters after trim, literal prefix on `nameKey`. Blank matches all. |
| `category` | Trimmed. Empty means all; otherwise exactly `TOOLS`, `OFFICE` or `ELECTRONICS` (case-sensitive). |
| `page` | 0–1000 |
| `size` | 1–100 |

Invalid input returns `400 {"status":400,"error":"Bad Request","message":"..."}`.
Response: `{ items: [{id, name, category, priceCents}], page, size, total, totalPages }`.

## Design notes

- **No regex from user input.** The prefix match is a range query, `nameKey >= q AND nameKey < upperBound(q)`,
  where the upper bound increments the last code point of `q`. Characters like `+ . *` are just characters,
  and a range on an indexed field is a tight index scan (`SearchText.prefixUpperBound`).
- **Everything happens in MongoDB.** The filter (`active=true` + category + prefix), the sort (`nameKey`, then `_id` as a
  tie-breaker), skip and limit are part of the query, and a projection returns only public fields. `total` comes from
  `countDocuments` on the same filter. When the requested page is past the end, the `find` is skipped.
- **Indexes** follow Equality → Sort → Range:
  - `{active, nameKey, _id}` serves searches without a category.
  - `{active, category, nameKey, _id}` serves searches with a category.

  Both return documents already in sort order, so there is no blocking sort; the integration test asserts this through `explain()`.
- **Validation** takes raw strings and checks them in a pure `SearchQueryParser`, so a non-numeric `size` gets the same
  clear 400 as an out-of-range one, and the rules are unit-testable without Spring.
- **UI:** input is debounced by 300 ms. Each request has an `AbortController`, and responses from superseded requests are
  ignored even if they arrive. The page number is tied to the current query and category, so changing either goes back to
  page 0 without first requesting a stale page. Paging is server-side only.

### Trade-offs / not done (time-box)

- Exact `total` costs a second index scan per request. On very broad queries a capped or estimated count would be cheaper.
- `skip` gets slower on deep pages. The spec caps it (page ≤ 1000, size ≤ 100). Keyset pagination on (`nameKey`, `_id`) would be the alternative.
- No p50/p95 benchmark was recorded. The index usage is verified with `explain()` on a smaller seed in the tests.
- No Playwright tests. Browser behaviour (debounce, stale responses, paging) is covered with React Testing Library and a mocked `fetch`.

## AI usage

I used **Claude Code** to draft the backend, frontend, tests and this README from the spec's acceptance criteria.

How I checked the result:

- Ran `mvn test` (41 tests, including 8 MongoDB integration tests via Testcontainers) and `npm test` (8 tests). All pass.
- Ran the app locally and checked the A3–A7 cases by hand in the browser: `alpha` + Tools, `A+B`, `.*`, paging, category reset, and the error state with the API stopped.
- Running the tests surfaced a Docker 29 / Testcontainers API-version incompatibility, fixed with docker-java.properties.
- Reviewed the generated code and asked for changes:
  - the frontend was flat, so I had it split into `api/`, `components/`, `hooks/`, `pages/`, `tests/` and `utils/`;
  - the UI was too basic, so I had it restyled;
  - the product ID moved from its own column to a line under the name;
  - comments that only restated the code were removed;
  - renamed the search label to 'Product'; made Next the primary button; increased the base font size
  - Noticed paging left the page scrolled to the bottom; added scroll-to-top on Next/Previous.