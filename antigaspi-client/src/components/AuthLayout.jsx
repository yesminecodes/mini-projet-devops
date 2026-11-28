import Brand from './Brand.jsx';

export default function AuthLayout({ title, intro, children, footer }) {
  return (
    <main className="auth">
      <aside className="auth__aside">
        <Brand light />
        <div className="auth__pitch">
          <h2>Sauvez un repas, gardez votre budget.</h2>
          <p>Réservez les invendus de vos commerces préférés et retirez-les avec un code.</p>
        </div>
      </aside>
      <section className="auth__panel">
        <div className="auth__card">
          <h1>{title}</h1>
          <p className="auth__intro">{intro}</p>
          {children}
          <p className="auth__footer">{footer}</p>
        </div>
      </section>
    </main>
  );
}
