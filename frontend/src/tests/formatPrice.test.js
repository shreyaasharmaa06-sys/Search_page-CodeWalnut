import { describe, expect, it } from 'vitest';
import { formatPrice } from '../utils/formatPrice.js';

describe('formatPrice', () => {
  it('formats cents as US dollars', () => {
    expect(formatPrice(10000)).toBe('$100.00');
    expect(formatPrice(450)).toBe('$4.50');
    expect(formatPrice(0)).toBe('$0.00');
  });
});
