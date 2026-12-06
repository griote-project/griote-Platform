// src/App.tsx
import { lazy, Suspense, useEffect } from "react";
import { LazyMotion } from "motion/react";
import { BrowserRouter, Routes, Route } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { TooltipProvider } from "@/components/ui/tooltip";
import { Toaster as Sonner } from "@/components/ui/sonner";

import { AuthProvider } from "@/auth/AuthProvider";
import { dismissSplash } from "@/lib/splash";

import { PageFallback } from "@/components/layout/PageFallback";
import PublicRoutes from "@/routes/PublicRoutes";

// Most visitors never sign in, and fewer still open the back office: neither ships with the first page.
const AdminRoutes = lazy(() => import("@/routes/AdminRoutes"));
const UserRoutes = lazy(() => import("@/routes/UserRoutes"));

const queryClient = new QueryClient();

// The animation engine arrives after the first paint, in a chunk of its own; `strict` makes a stray
// full `motion` component fail loudly instead of pulling the whole engine back into the first bundle.
const loadMotionFeatures = () => import("@/lib/motionFeatures").then((module) => module.default);

export default function App() {
  useEffect(dismissSplash, []);

  return (
    <QueryClientProvider client={queryClient}>
      <LazyMotion features={loadMotionFeatures} strict>
        <TooltipProvider>
          <Sonner richColors position="top-right" />
          <BrowserRouter>
            <AuthProvider>
              <Suspense fallback={<PageFallback />}>
                <Routes>
                  <Route path="/mon-compte/*" element={<UserRoutes />} />
                  <Route path="/admin/*" element={<AdminRoutes />} />
                  <Route path="/*" element={<PublicRoutes />} />
                </Routes>
              </Suspense>
            </AuthProvider>
          </BrowserRouter>
        </TooltipProvider>
      </LazyMotion>
    </QueryClientProvider>
  );
}
