import { BrowserRouter as Router, useLocation } from 'react-router-dom';
import { useEffect } from 'react';
import { ToastProvider } from '@/shared/ui/Toast';
import AppRoutes from '@/app/routes/AppRoutes';
import useAuthStore from '@/shared/store/useAuthStore';
import { getMyInfo } from '@/features/auth/api';
import { Toaster } from 'react-hot-toast';

// Scroll to top on route change (instant, not smooth)
function ScrollToTop() {
  const { pathname } = useLocation();
  useEffect(() => {
    window.scrollTo({ top: 0, behavior: 'instant' });
  }, [pathname]);
  return null;
}

function App() {
  const { token, user, setUser, setHydrating, logout } = useAuthStore();

  useEffect(() => {
    if (token && !user) {
      setHydrating(true);
      getMyInfo()
        .then((res) => {
          setUser(res);
        })
        .catch((err) => {
          console.error('Failed to restore session:', err);
          logout();
        })
        .finally(() => {
          setHydrating(false);
        });
    }
  }, [token, user, setUser, setHydrating, logout]);

  return (
    <ToastProvider>
      <Toaster position="top-right" />
      <Router>
        <ScrollToTop />
        <AppRoutes />
      </Router>
    </ToastProvider>
  );
}

export default App;
