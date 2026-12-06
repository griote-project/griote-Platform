// src/routes/UserRoutes.tsx
import { lazy } from "react";
import { Routes, Route } from "react-router-dom";
import ProtectedRoute from "@/auth/ProtectedRoute";
import MainLayout from "@/components/layout/PublicLayout";

const Account = lazy(() => import("@/pages/account/Account"));
const DepotCreation = lazy(() => import("@/pages/depots/DepotCreation"));
const NotFound = lazy(() => import("@/pages/common/NotFound"));

export default function UserRoutes() {
  return (
    <Routes>
      <Route element={<MainLayout />}>
        <Route
          path="/"
          element={
            <ProtectedRoute memberOnly>
              <Account />
            </ProtectedRoute>
          }
        />
        <Route
          path="/depot-creation"
          element={
            <ProtectedRoute memberOnly>
              <DepotCreation />
            </ProtectedRoute>
          }
        />
        <Route path="*" element={<NotFound />} />
      </Route>
    </Routes>
  );
}
