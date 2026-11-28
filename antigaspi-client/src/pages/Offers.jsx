import Page from '../components/Page.jsx';
import OffersExplorer from '../components/OffersExplorer.jsx';

export default function Offers() {
  return (
    <Page title="Offres du soir" intro="Les invendus des commerces autour de vous, à petit prix.">
      <OffersExplorer />
    </Page>
  );
}
