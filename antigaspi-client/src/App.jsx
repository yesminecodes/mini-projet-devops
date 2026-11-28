import { useEffect } from 'react';
import { Navigate, Route, Routes, useLocation } from 'react-router-dom';
import { RequireAuth } from './auth/AuthContext.jsx';
import Home from './pages/Home.jsx';
import Offers from './pages/Offers.jsx';
import Login from './pages/Login.jsx';
import Register from './pages/Register.jsx';
import OfferDetail from './pages/OfferDetail.jsx';
import Orders from './pages/Orders.jsx';
import Order from './pages/Order.jsx';
import Favorites from './pages/Favorites.jsx';
import MerchantLayout from './pages/merchant/MerchantLayout.jsx';
import Dashboard from './pages/merchant/Dashboard.jsx';
import MerchantOffers from './pages/merchant/Offers.jsx';
import Reservations from './pages/merchant/Reservations.jsx';
import Pickup from './pages/merchant/Pickup.jsx';
import MerchantPayouts from './pages/merchant/Payouts.jsx';
import AdminDashboard from './pages/admin/Dashboard.jsx';
import AdminCommerces from './pages/admin/Commerces.jsx';
import AdminUsers from './pages/admin/Users.jsx';
import AdminReviews from './pages/admin/Reviews.jsx';
import AdminRefunds from './pages/admin/Refunds.jsx';
import AdminPayouts from './pages/admin/Payouts.jsx';
import AdminSettings from './pages/admin/Settings.jsx';

function ScrollManager() {
  const { pathname, hash } = useLocation();
  useEffect(() => {
    if (hash) {
      const t = setTimeout(() => document.querySelector(hash)?.scrollIntoView(), 0);
      return () => clearTimeout(t);
    }
    window.scrollTo(0, 0);
  }, [pathname, hash]);
  return null;
}

export default function App() {
  return (
    <>
      <ScrollManager />
      <Routes>
        <Route path="/" element={<Home />} />
        <Route path="/offres" element={<Offers />} />
        <Route path="/connexion" element={<Login />} />
        <Route path="/inscription" element={<Register />} />
        <Route path="/offres/:id" element={<OfferDetail />} />

        <Route element={<RequireAuth role="CLIENT" />}>
          <Route path="/commandes" element={<Orders />} />
          <Route path="/commandes/:id" element={<Order />} />
          <Route path="/favoris" element={<Favorites />} />
        </Route>

        <Route element={<RequireAuth role="COMMERCANT" />}>
          <Route element={<MerchantLayout />}>
            <Route path="/commercant" element={<Dashboard />} />
            <Route path="/commercant/offres" element={<MerchantOffers />} />
            <Route path="/commercant/reservations" element={<Reservations />} />
            <Route path="/commercant/retrait" element={<Pickup />} />
            <Route path="/commercant/reversements" element={<MerchantPayouts />} />
          </Route>
        </Route>

        <Route element={<RequireAuth role="ADMIN" />}>
          <Route path="/admin" element={<AdminDashboard />} />
          <Route path="/admin/commerces" element={<AdminCommerces />} />
          <Route path="/admin/utilisateurs" element={<AdminUsers />} />
          <Route path="/admin/avis" element={<AdminReviews />} />
          <Route path="/admin/remboursements" element={<AdminRefunds />} />
          <Route path="/admin/reversements" element={<AdminPayouts />} />
          <Route path="/admin/parametres" element={<AdminSettings />} />
        </Route>

        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </>
  );
}
