import '@testing-library/jest-dom/vitest';
import { beforeEach, vi } from 'vitest';

// jsdom doesn't implement scrolling
beforeEach(() => {
  window.scrollTo = vi.fn();
});
