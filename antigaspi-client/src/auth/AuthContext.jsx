import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
/*useEffect exécute du code au démarrage du composant (ici : demander au serveur qui est connecté).*/
import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { api } from '../api.js';
import { homeFor } from './session.js';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  /*loading vaut true tant que le serveur n'a pas répondu à /me.*/
  const [loading, setLoading] = useState(true);

  /*Au démarrage : le navigateur envoie le cookie tout seul, le serveur dit si on est connecté.*/
  useEffect(() => {
    api.get('/api/auth/me')
      .then((data) => setUser(data.utilisateur))
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  }, []);

  const login = useCallback(async (email, motDePasse) => {
    const data = await api.post('/api/auth/login', { email: email.trim(), motDePasse });
    /*Le serveur a posé le cookie : on garde seulement l'utilisateur en mémoire.*/
    setUser(data.utilisateur);
    return data.utilisateur;
  }, []);

  const register = useCallback((payload) => api.post('/api/auth/register', payload), []);

  const logout = useCallback(async () => {
    /*Seul le serveur peut supprimer un cookie httpOnly.*/
    await api.post('/api/auth/logout');
    setUser(null);
  }, []);

  const value = useMemo(
    () => ({ user, loading, login, register, logout }),
    [user, loading, login, register, logout]
  );
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export const useAuth = () => useContext(AuthContext);

export function RequireAuth({ role }) {
  const { user, loading } = useAuth();
  const location = useLocation();

  /*On attend la réponse de /me, sinon un simple rafraîchissement renverrait vers /connexion.*/
  if (loading) return null;
  if (!user) {
    return <Navigate to="/connexion" replace state={{ from: location.pathname, message: 'Connectez-vous pour accéder à cette page.' }} />;
  }
  if (role && user.role !== role) return <Navigate to={homeFor(user.role)} replace />;
  return <Outlet />;
}