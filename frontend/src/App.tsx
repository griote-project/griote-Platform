// src/App.tsx
import { LazyMotion } from "motion/react";
import { BrowserRouter, Routes, Route } from "react-router-dom";
import { QueryClient, QueryClientProvider } from "@tanstack/react-query";
import { TooltipProvider } from "@/components/ui/tooltip";
import { Toaster as Sonner } from "@/components/ui/sonner";

import { AuthProvider } from "@/auth/AuthProvider";

import AdminRoutes from "@/routes/AdminRoutes";
import UserRoutes from "@/routes/UserRoutes";
import PublicRoutes from "@/routes/PublicRoutes";

const queryClient = new QueryClient();

// The animation engine arrives after the first paint, in a chunk of its own; `strict` makes a stray
// full `motion` component fail loudly instead of pulling the whole engine back into the first bundle.
const loadMotionFeatures = () => import("@/lib/motionFeatures").then((module) => module.default);

export default function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <LazyMotion features={loadMotionFeatures} strict>
        <TooltipProvider>
          <Sonner richColors position="top-right" />
          <BrowserRouter>
            <AuthProvider>
              <Routes>
                <Route path="/mon-compte/*" element={<UserRoutes />} />
                <Route path="/admin/*" element={<AdminRoutes />} />
                <Route path="/*" element={<PublicRoutes />} />
              </Routes>
            </AuthProvider>
          </BrowserRouter>
        </TooltipProvider>
      </LazyMotion>
    </QueryClientProvider>
  );
}
