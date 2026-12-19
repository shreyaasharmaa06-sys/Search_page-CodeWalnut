import { CATEGORIES } from '../constants/search.js';

export default function CategoryBadge({ value }) {
  const category = CATEGORIES.find((c) => c.value === value);
  return (
    <span className={`badge rounded-pill fw-medium ${category?.badge ?? 'text-bg-secondary'}`}>
      {category?.label ?? value}
    </span>
  );
}
