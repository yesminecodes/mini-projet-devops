import { useState } from 'react';
import { Link, NavLink, useNavigate } from 'react-router-dom';
/*Link est un lien interne qui change de page sans recharger tout le site.
NavLink est un Link qui sait si la page qu'il désigne est la page actuelle.*/
import Brand from './Brand.jsx';
import { useAuth } from '../auth/AuthContext.jsx';

export default function Header() {
  const [open, setOpen] = useState(false);
  const { user, logout } = useAuth();
  const navigate = useNavigate();
  const close = () => setOpen(false);

  const signOut = () => {
    close();
    logout();
    navigate('/');
  };

  const link = ({ isActive }) => (isActive ? 'is-current' : undefined);

  return (
    <header className="header">
      <div className="container header__inner">
        <Brand />
        <button
          type="button"
          className="header__toggle"
          aria-expanded={open}
          aria-controls="main-nav"
          onClick={() => setOpen((o) => !o)}
        >
          {open ? 'Fermer' : 'Menu'}
        </button>
        <nav id="main-nav" className={'header__nav' + (open ? ' is-open' : '')} aria-label="Navigation principale">
          {user?.role === 'ADMIN' ? (
            <>
              <NavLink to="/admin" end className={link} onClick={close}>Tableau de bord</NavLink>
              <NavLink to="/admin/commerces" className={link} onClick={close}>Commerces</NavLink>
              <NavLink to="/admin/utilisateurs" className={link} onClick={close}>Utilisateurs</NavLink>
              <NavLink to="/admin/avis" className={link} onClick={close}>Avis</NavLink>
              <NavLink to="/admin/remboursements" className={link} onClick={close}>Remboursements</NavLink>
              <NavLink to="/admin/reversements" className={link} onClick={close}>Reversements</NavLink>
              <NavLink to="/admin/parametres" className={link} onClick={close}>Paramètres</NavLink>
            </>
          ) : user?.role === 'COMMERCANT' ? (
            <>
              <NavLink to="/commercant" end className={link} onClick={close}>Tableau de bord</NavLink>
              <NavLink to="/commercant/offres" className={link} onClick={close}>Mes offres</NavLink>
              <NavLink to="/commercant/reservations" className={link} onClick={close}>Réservations</NavLink>
              <NavLink to="/commercant/retrait" className={link} onClick={close}>Retrait</NavLink>
            </>
          ) : (
            <>
              <Link to="/offres" onClick={close}>Offres du soir</Link>
              {user ? (
                <>
                  <NavLink to="/commandes" className={link} onClick={close}>Mes commandes</NavLink>
                  <NavLink to="/favoris" className={link} onClick={close}>Favoris</NavLink>
                </>
              ) : (
                <>
                  <Link to="/#comment" onClick={close}>Comment ça marche</Link>
                  <Link to="/#pourquoi" onClick={close}>Pourquoi AntiGaspi</Link>
                </>
              )}
            </>
          )}
          <div className="header__actions">
            {user ? (
              <>
                <span className="header__user">Bonjour {user.prenom}</span>
                <button type="button" className="btn btn--ghost" onClick={signOut}>Se déconnecter</button>
              </>
            ) : (
              <>
                <Link to="/connexion" className="btn btn--ghost" onClick={close}>Se connecter</Link>
                <Link to="/inscription" className="btn btn--solid" onClick={close}>Créer un compte</Link>
              </>
            )}
          </div>
        </nav>
      </div>
    </header>
  );
}
