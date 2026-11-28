import { Link } from 'react-router-dom';
import photo from '../assets/picto-gaspillage-alimentaire.png';

export default function Brand({ light = false }) {
  return (
    <Link to="/" className={'brand' + (light ? ' brand--light' : '')} aria-label="AntiGaspi, retour à l'accueil">
      <img className="brand__logo" src={photo} alt="" style={{ width: '60px', height: '40px' }} />
      <span>AntiGaspi</span>
    </Link>
  );
}
