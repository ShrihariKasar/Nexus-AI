import { useState, useCallback } from 'react';
import { AxiosError } from 'axios';
import type { LoadingState } from '@/api/types/common';

export function useApi<T, A extends unknown[] = []>(
  apiFn: (...args: A) => Promise<T>
) {
  const [data, setData] = useState<T | null>(null);
  const [state, setState] = useState<LoadingState>('idle');
  const [error, setError] = useState<string | null>(null);

  const execute = useCallback(
    async (...args: A) => {
      setState('loading');
      setError(null);
      try {
        const result = await apiFn(...args);
        setData(result);
        setState('success');
        return result;
      } catch (e) {
        const msg =
          e instanceof AxiosError
            ? (e.response?.data?.message ?? e.message)
            : 'An error occurred';
        setError(msg);
        setState('error');
        throw e;
      }
    },
    [apiFn]
  );

  return { data, state, error, isLoading: state === 'loading', execute };
}
