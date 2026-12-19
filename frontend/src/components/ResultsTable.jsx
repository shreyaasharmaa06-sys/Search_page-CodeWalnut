import { formatPrice } from '../utils/formatPrice.js';
import CategoryBadge from './CategoryBadge.jsx';

export default function ResultsTable({ items, loading }) {
  return (
    <div className={`table-responsive ${loading ? 'is-loading' : ''}`}>
      <table className="table table-hover align-middle mb-0 results-table" aria-busy={loading}>
        <thead>
          <tr>
            <th scope="col" className="ps-3 ps-md-4">
              Product
            </th>
            <th scope="col">Category</th>
            <th scope="col" className="text-end pe-3 pe-md-4">
              Price
            </th>
          </tr>
        </thead>
        <tbody>
          {items.map((item) => (
            <tr key={item.id}>
              <td className="ps-3 ps-md-4">
                <div className="fw-semibold">{item.name}</div>
                <div className="small text-body-secondary">{item.id}</div>
              </td>
              <td>
                <CategoryBadge value={item.category} />
              </td>
              <td className="text-end pe-3 pe-md-4 price fw-medium">{formatPrice(item.priceCents)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
