import Header from './Header.jsx';
import Footer from './Footer.jsx';

export default function Page({ title, intro, actions, children, narrow = false }) {
  return (
    <>
      <Header />
      <main className="page">
        <div className={'container' + (narrow ? ' container--narrow' : '')}>
          <div className="page__head">
            <div>
              <h1 className="page__title">{title}</h1>
              {intro && <p className="page__intro">{intro}</p>}
            </div>
            {actions}
          </div>
          {children}
        </div>
      </main>
      <Footer />
    </>
  );
}

export function Loading({ label = 'Chargement…' }) {
  return <p className="state" role="status">{label}</p>;
}

export function ErrorBox({ message, onRetry }) {
  return (
    <div className="alert" role="alert">
      <p>{message}</p>
      {onRetry && <button type="button" className="btn btn--ghost btn--sm" onClick={() => onRetry()}>Réessayer</button>}
    </div>
  );
}
