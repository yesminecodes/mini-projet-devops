import Page, { ErrorBox, Loading } from '../../components/Page.jsx';

export default function AdminPage({ title, intro, state, children, actions }) {
  return (
    <Page title={title} intro={intro} actions={actions}>
      {state?.loading && <Loading />}
      {state?.error && <ErrorBox message={state.error} onRetry={() => state.reload()} />}
      {!state?.loading && !state?.error && children}
    </Page>
  );
}

export function useAction(setMsg, reload) {
  return async (fn, ok) => {
    try {
      await fn();
      setMsg(ok || '');
      reload(true);
    } catch (e) {
      setMsg(e.message);
    }
  };
}
