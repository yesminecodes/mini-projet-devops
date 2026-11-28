import { api } from '../api.js';
import { useAsync } from './useAsync.js';

export function useCategories() {
  const { data } = useAsync(() => api.get('/api/categories'), []);
  return (data || []).map((c) => c.nom);
}
