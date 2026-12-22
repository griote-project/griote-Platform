// src/routes/AdminRoutes.tsx

import { lazy } from "react";
import { Routes, Route, Navigate } from "react-router-dom";
import ProtectedRoute from "../auth/ProtectedRoute";
import AdminLayout from "../components/admin/AdminLayout"; // ou ton chemin exact

const AdminDashboard = lazy(() => import("../pages/admin/AdminDashboard"));
const AdminAudience = lazy(() => import("../pages/admin/AdminAudience"));
const AdminMonitoring = lazy(() => import("../pages/admin/AdminMonitoring"));
const AdminAnnouncements = lazy(() => import("../pages/admin/announcements/AdminAnnouncements"));
const AdminUsers = lazy(() => import("../pages/admin/users/AdminUsers"));
const AdminCategories = lazy(() => import("../pages/admin/categories/AdminCategories"));
const AdminInstitutions = lazy(() => import("../pages/admin/institutions/AdminInstitutions"));
const AdminTags = lazy(() => import("../pages/admin/tags/AdminTags"));
const AdminDepots = lazy(() => import("../pages/admin/AdminDepots"));
const AdminDepotReview = lazy(() => import("../pages/admin/AdminDepotReview"));
const AdminArticles = lazy(() => import("../pages/admin/articles/AdminArticles"));
const AdminSite = lazy(() => import("../pages/admin/site/AdminSite"));
const AdminGallery = lazy(() => import("../pages/admin/AdminGallery"));
const NotFound = lazy(() => import("@/pages/common/NotFound"));

export default function AdminRoutes() {
  return (
    <ProtectedRoute adminOnly>
      <Routes>
        {/* Route parent avec le layout */}
        <Route element={<AdminLayout />}>
          <Route index element={<AdminDashboard />} />
          <Route path="dashboard" element={<Navigate to="/admin" replace />} />
          <Route path="stats" element={<Navigate to="/admin" replace />} />
          <Route path="audience" element={<AdminAudience />} />
          <Route path="monitoring" element={<AdminMonitoring />} />
          <Route path="announcements" element={<AdminAnnouncements />} />
          <Route path="users" element={<AdminUsers />} />
          <Route path="categories" element={<AdminCategories />} />
          <Route path="institutions" element={<AdminInstitutions />} />
          <Route path="tags" element={<AdminTags />} />
          <Route path="depots" element={<AdminDepots />} />
          <Route path="depots/:id" element={<AdminDepotReview />} />
          <Route path="articles" element={<AdminArticles />} />
          <Route path="site" element={<AdminSite />} />
          <Route path="gallery" element={<AdminGallery />} />
          <Route path="*" element={<NotFound />} />
        </Route>
      </Routes>
    </ProtectedRoute>
  );
}
