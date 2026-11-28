import { useCallback, useEffect, useRef, useState } from 'react';

export function useAsync(fn, deps = []) {
  const [state, setState] = useState({ data: null, error: '', loading: true });
  const fnRef = useRef(fn);
  fnRef.current = fn;
  const alive = useRef(true);
  useEffect(() => {
    alive.current = true;
    return () => { alive.current = false; };
  }, []);

  const run = useCallback(async (silent = false) => {
    if (!silent) setState((s) => ({ ...s, loading: true, error: '' }));
    try {
      const data = await fnRef.current();
      if (alive.current) setState({ data, error: '', loading: false });
    } catch (e) {
      if (alive.current) setState((s) => ({ data: silent ? s.data : null, error: e.message, loading: false }));
    }
  }, []);

  useEffect(() => { run(); }, deps);

  return { ...state, reload: run };
}
