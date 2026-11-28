import { Link } from 'react-router-dom';
import Brand from './Brand.jsx';

export default function Footer() {
  return (
    <footer className="footer">
      <div className="container footer__inner">
        <div>
          <Brand light />
          <p className="footer__text">
            Les bons produits du jour méritent d’être mangés, pas jetés.
          </p>
        </div>
        <nav aria-label="Liens du pied de page" className="footer__links">
          <Link to="/offres">Offres du soir</Link>
          <Link to="/#comment">Comment ça marche</Link>
          <Link to="/connexion">Se connecter</Link>
          <Link to="/inscription">Créer un compte</Link>
        </nav>
      </div>
      <div className="container footer__legal">
        GHODHBANE Yesmine, ISET Nabeul, année universitaire 2026/2027.
      </div>
    </footer>
  );
}
