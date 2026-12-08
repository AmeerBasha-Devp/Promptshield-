import { Navigate, Outlet } from 'react-router-dom';
import { useAuth } from './AuthContext.jsx';

/** Wrap pages that need login. Real protection is on the backend; this only improves the UX. */
export default function ProtectedRoute() {
  const { isAuthenticated, loading } = useAuth();
  if (loading) return <p className="center">Loading…</p>;
  return isAuthenticated ? <Outlet /> : <Navigate to="/login" replace />;
}
