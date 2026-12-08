import { Navigate, Outlet } from "react-router-dom";
import { useAuth } from "../../context/AuthContext";
import Spinner from "../common/Spinner";

function FullScreenLoader() {
  return (
    <div className="fullscreen-loader">
      <Spinner size={28} label="Loading" />
    </div>
  );
}

/** Only authenticated users may see the nested routes. */
export function ProtectedRoute() {
  const { status } = useAuth();
  if (status === "loading") return <FullScreenLoader />;
  if (status !== "authenticated") return <Navigate to="/login" replace />;
  return <Outlet />;
}

/** Login/register pages bounce signed-in users to the chat. */
export function PublicOnlyRoute() {
  const { status } = useAuth();
  if (status === "loading") return <FullScreenLoader />;
  if (status === "authenticated") return <Navigate to="/" replace />;
  return <Outlet />;
}
