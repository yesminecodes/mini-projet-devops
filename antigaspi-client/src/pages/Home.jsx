import { Link } from 'react-router-dom';
import Header from '../components/Header.jsx';
import Footer from '../components/Footer.jsx';
import OfferTag from '../components/OfferTag.jsx';
import { SHOWCASE } from '../data/offers.js';
import { useAuth } from '../auth/AuthContext.jsx';

const STEPS = [
  { title: 'Choisissez une offre', text: 'Parcourez les invendus du soir autour de vous et filtrez par type de commerce, prix ou régime.' },
  { title: 'Réservez et payez', text: 'Bloquez votre panier en un clic, puis payez en ligne ou directement sur place.' },
  { title: 'Retirez avec votre code', text: 'Présentez votre code de retrait au commerçant pendant le créneau indiqué.' },
];

const BENEFITS = [
  { title: 'Pour vous', text: "Des repas à petit prix, jusqu'à 70 % moins chers, et l'occasion de découvrir des commerces de votre quartier." },
  { title: 'Pour les commerçants', text: 'Un revenu sur des produits qui auraient été perdus, une nouvelle clientèle et une image de commerce responsable.' },
  { title: 'Pour la planète', text: 'Moins de déchets alimentaires, un impact écologique réduit et une prise de conscience qui se partage.' },
];

export default function Home() {
  const { user } = useAuth();

  return (
    <>
      <Header />
      <main>
        <section className="hero">
          <div className="container hero__grid">
            <div className="hero__copy">
              <h1>Les invendus du soir, jusqu'à 70 % moins chers</h1>
              <p className="hero__lead">
                Boulangeries, pâtisseries et restaurants près de chez vous mettent de côté ce qu'ils ne vendront pas.
                Réservez en ligne, payez comme vous voulez, retirez avec un code.
              </p>
            </div>

            <div className="hero__shelf" aria-hidden="true">
              <div className="hero__tags">
                <OfferTag offer={SHOWCASE[0]} tilt={-3} delay={150} large />
                <OfferTag offer={SHOWCASE[1]} tilt={2.5} delay={420} large />
              </div>
              <div className="hero__board" />
            </div>
          </div>
        </section>

        <section id="comment" className="section section--tint">
          <div className="container steps">
            <div className="steps__intro">
              <h2>Comment ça marche</h2>
              <p>En trois étapes seulement.</p>
            </div>
            <ol className="steps__list">
              {STEPS.map((s, i) => (
                <li key={s.title}>
                  <span className="steps__num" aria-hidden="true">{i + 1}</span>
                  <div>
                    <h3>{s.title}</h3>
                    <p>{s.text}</p>
                  </div>
                </li>
              ))}
            </ol>
          </div>
        </section>

        <section id="pourquoi" className="section">
          <div className="container">
            <h2>Pourquoi AntiGaspi</h2>
            <div className="benefits">
              {BENEFITS.map((b) => (
                <div key={b.title} className="benefit">
                  <h3>{b.title}</h3>
                  <p>{b.text}</p>
                </div>
              ))}
            </div>
          </div>
        </section>

        {!user && (
          <section className="cta">
            <div className="container cta__inner">
              <h2>Votre premier panier vous attend</h2>
              <p>Créez un compte gratuit en moins d'une minute.</p>
              <Link to="/inscription" className="btn btn--label">Créer un compte</Link>
            </div>
          </section>
        )}
      </main>
      <Footer />
    </>
  );
}
