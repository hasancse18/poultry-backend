import { useState, useMemo, useCallback } from 'react';
import { APP_CONFIG } from '../constants/app';

/**
 * Custom hook for handling backend pagination state (0-indexed Spring Data Page compatible)
 */
export function usePagination(initialSize = APP_CONFIG.defaultPageSize) {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(initialSize);

  const nextPage = useCallback(() => setPage((prev) => prev + 1), []);
  const prevPage = useCallback(() => setPage((prev) => Math.max(0, prev - 1)), []);
  const resetPage = useCallback(() => setPage(0), []);

  const changePage = useCallback((newPage) => {
    setPage(Math.max(0, newPage));
  }, []);

  const changeSize = useCallback((newSize) => {
    setSize(newSize);
    setPage(0); // reset to first page when page size changes
  }, []);

  return {
    page,
    size,
    setPage: changePage,
    setSize: changeSize,
    nextPage,
    prevPage,
    resetPage,
  };
}
