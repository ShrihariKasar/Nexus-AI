import { lazy, Suspense } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import { ThemeProvider } from '@/contexts/ThemeContext';
import { AuthProvider } from '@/contexts/AuthContext';
import { WorkspaceProvider } from '@/contexts/WorkspaceContext';
import { ToastProvider } from '@/contexts/ToastContext';
import AppLayout from '@/components/layout/AppLayout';
import PublicLayout from '@/components/layout/PublicLayout';
import { MainLoader, NexusPageProgress } from '@/components/ui/loaders';
import { CookieConsentBanner } from '@/components/legal/CookieConsentBanner';
import { ROUTES } from '@/utils/constants';

const LandingPage        = lazy(() => import('@/pages/public/LandingPage'));
const LoginPage          = lazy(() => import('@/pages/public/LoginPage'));
const RegisterPage       = lazy(() => import('@/pages/public/RegisterPage'));
const DocumentationPage  = lazy(() => import('@/pages/public/DocumentationPage'));
const PrivacyPolicyPage  = lazy(() => import('@/pages/public/PrivacyPolicyPage'));
const TermsOfServicePage = lazy(() => import('@/pages/public/TermsOfServicePage'));
const CookiePolicyPage   = lazy(() => import('@/pages/public/CookiePolicyPage'));
const AcceptableUsePage  = lazy(() => import('@/pages/public/AcceptableUsePage'));
const DashboardPage     = lazy(() => import('@/pages/app/DashboardPage'));
const ChatPage          = lazy(() => import('@/pages/app/ChatPage'));
const KnowledgeBasesPage= lazy(() => import('@/pages/app/KnowledgeBasesPage'));
const DocumentsPage     = lazy(() => import('@/pages/app/DocumentsPage'));
const SearchPage        = lazy(() => import('@/pages/app/SearchPage'));
const AnalyticsPage     = lazy(() => import('@/pages/app/AnalyticsPage'));
const TeamPage          = lazy(() => import('@/pages/app/TeamPage'));
const SettingsPage      = lazy(() => import('@/pages/app/SettingsPage'));
const BillingPage       = lazy(() => import('@/pages/app/BillingPage'));

const Fallback = () => (
  <MainLoader fullScreen message="Initializing Knowledge Engine..." showTagline />
);

export default function App() {
  return (
    <ThemeProvider>
      <AuthProvider>
        <WorkspaceProvider>
          <ToastProvider>
            <BrowserRouter>
            <NexusPageProgress />
            <Suspense fallback={<Fallback />}>
              <Routes>
                <Route element={<PublicLayout />}>
                  <Route path={ROUTES.HOME}     element={<LandingPage />} />
                  <Route path={ROUTES.LOGIN}    element={<LoginPage />} />
                  <Route path={ROUTES.REGISTER} element={<RegisterPage />} />
                  <Route path={ROUTES.DOCS}     element={<DocumentationPage />} />
                  <Route path={ROUTES.PRIVACY}  element={<PrivacyPolicyPage />} />
                  <Route path={ROUTES.TERMS}    element={<TermsOfServicePage />} />
                  <Route path={ROUTES.COOKIES}  element={<CookiePolicyPage />} />
                  <Route path={ROUTES.AUP}      element={<AcceptableUsePage />} />
                </Route>
                <Route path="/app" element={<AppLayout />}>
                  <Route index element={<Navigate to={ROUTES.DASHBOARD} replace />} />
                  <Route path="dashboard"      element={<DashboardPage />} />
                  <Route path="chat"           element={<ChatPage />} />
                  <Route path="knowledge-bases"element={<KnowledgeBasesPage />} />
                  <Route path="documents"      element={<DocumentsPage />} />
                  <Route path="search"         element={<SearchPage />} />
                  <Route path="analytics"      element={<AnalyticsPage />} />
                  <Route path="team"           element={<TeamPage />} />
                  <Route path="settings"       element={<SettingsPage />} />
                  <Route path="billing"        element={<BillingPage />} />
                </Route>
                <Route path="*" element={<Navigate to={ROUTES.HOME} replace />} />
              </Routes>
            </Suspense>
            <CookieConsentBanner />
          </BrowserRouter>
          </ToastProvider>
        </WorkspaceProvider>
      </AuthProvider>
    </ThemeProvider>
  );
}
