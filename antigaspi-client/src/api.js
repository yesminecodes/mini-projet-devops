import { compressImage } from './lib/image.js';

const BASE = import.meta.env.VITE_API_URL || '';

async function request(method, url, body) {
  let res;
  try {
    res = await fetch(BASE + url, {
      method,
      credentials: 'include', // le navigateur envoie le cookie httpOnly
      headers: { 'Content-Type': 'application/json' },
      body: body === undefined ? undefined : JSON.stringify(body),
    });
  } catch {
    const err = new Error('Le serveur est indisponible. Réessayez dans un instant.');
    err.status = 0;
    throw err;
  }
  const data = res.status === 204 ? null : await res.json().catch(() => null);
  if (!res.ok) {
    const err = new Error(data?.message || 'Une erreur est survenue. Réessayez.');
    err.status = res.status;
    throw err;
  }
  return data;
}

export const api = {
  get: (url) => request('GET', url),
  post: (url, body) => request('POST', url, body),
  put: (url, body) => request('PUT', url, body),
  del: (url) => request('DELETE', url),
};

export async function uploadPhoto(file) {
  const blob = await compressImage(file);
  const form = new FormData();
  form.append('fichier', blob, 'photo.jpg');
  let res;
  try {
    // Pas de Content-Type ici : le navigateur le génère pour FormData
    res = await fetch(BASE + '/api/commercant/photos', {
      method: 'POST',
      credentials: 'include',
      body: form,
    });
  } catch {
    throw new Error('Le serveur est indisponible. Réessayez dans un instant.');
  }
  const data = await res.json().catch(() => null);
  if (!res.ok) throw new Error(data?.message || "L'envoi de la photo a échoué.");
  return data.url;
}