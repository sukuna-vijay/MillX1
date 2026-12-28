import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import { SyncProvider } from './context/SyncContext';

import SplashPage from './pages/auth/SplashPage';
import RoleSelectionPage from './pages/auth/RoleSelectionPage';
import LoginPage from './pages/auth/LoginPage';
import SignUpPage from './pages/auth/SignUpPage';
import VerifyOtpPage from './pages/auth/VerifyOtpPage';
import ForgotPasswordPage from './pages/auth/ForgotPasswordPage';
import ResetPasswordPage from './pages/auth/ResetPasswordPage';

import UserHomePage from './pages/user/UserHomePage';
import UserMachineDetailsPage from './pages/user/UserMachineDetailsPage';
import UserProductsPage from './pages/user/UserProductsPage';
import UserProductDetailsPage from './pages/user/UserProductDetailsPage';
import UserPaymentPage from './pages/user/UserPaymentPage';
import UserOrdersPage from './pages/user/UserOrdersPage';
import UserFeedbackPage from './pages/user/UserFeedbackPage';
import UserNotificationsPage from './pages/user/UserNotificationsPage';
import UserProfilePage from './pages/user/UserProfilePage';

import AdminDashboardPage from './pages/admin/AdminDashboardPage';
import AdminMachinesPage from './pages/admin/AdminMachinesPage';
import AdminOrdersPage from './pages/admin/AdminOrdersPage';
import AdminStockPage from './pages/admin/AdminStockPage';
import AdminPricesPage from './pages/admin/AdminPricesPage';
import AdminFeedbackPage from './pages/admin/AdminFeedbackPage';
import AdminPaymentSettingsPage from './pages/admin/AdminPaymentSettingsPage';
import AdminNotificationsPage from './pages/admin/AdminNotificationsPage';
import AdminProfilePage from './pages/admin/AdminProfilePage';

function ProtectedRoute({ allowedRole, children }) {
  const { isAuthenticated, role } = useAuth();
  if (!isAuthenticated) {
    return <Navigate to="/role-selection" replace />;
  }
  if (allowedRole && role !== allowedRole) {
    return <Navigate to={role === 'admin' ? '/admin/dashboard' : '/user/home'} replace />;
  }
  return children;
}

export default function App() {
  return (
    <AuthProvider>
      <SyncProvider>
        <BrowserRouter>
          <Routes>
            <Route path="/" element={<SplashPage />} />
            <Route path="/role-selection" element={<RoleSelectionPage />} />
            <Route path="/login/:roleType" element={<LoginPage />} />
            <Route path="/signup" element={<SignUpPage />} />
            <Route path="/verify-otp" element={<VerifyOtpPage />} />
            <Route path="/forgot-password" element={<ForgotPasswordPage />} />
            <Route path="/reset-password" element={<ResetPasswordPage />} />

            {/* User Routes (strictly matching current Android app) */}
            <Route path="/user/home" element={<ProtectedRoute allowedRole="user"><UserHomePage /></ProtectedRoute>} />
            <Route path="/user/machines/:id" element={<ProtectedRoute allowedRole="user"><UserMachineDetailsPage /></ProtectedRoute>} />
            <Route path="/user/products" element={<ProtectedRoute allowedRole="user"><UserProductsPage /></ProtectedRoute>} />
            <Route path="/user/products/:id" element={<ProtectedRoute allowedRole="user"><UserProductDetailsPage /></ProtectedRoute>} />
            <Route path="/user/payment" element={<ProtectedRoute allowedRole="user"><UserPaymentPage /></ProtectedRoute>} />
            <Route path="/user/orders" element={<ProtectedRoute allowedRole="user"><UserOrdersPage /></ProtectedRoute>} />
            <Route path="/user/feedback" element={<ProtectedRoute allowedRole="user"><UserFeedbackPage /></ProtectedRoute>} />
            <Route path="/user/notifications" element={<ProtectedRoute allowedRole="user"><UserNotificationsPage /></ProtectedRoute>} />
            <Route path="/user/profile" element={<ProtectedRoute allowedRole="user"><UserProfilePage /></ProtectedRoute>} />

            {/* Admin Routes (strictly matching current Android app) */}
            <Route path="/admin/dashboard" element={<ProtectedRoute allowedRole="admin"><AdminDashboardPage /></ProtectedRoute>} />
            <Route path="/admin/machines" element={<ProtectedRoute allowedRole="admin"><AdminMachinesPage /></ProtectedRoute>} />
            <Route path="/admin/orders" element={<ProtectedRoute allowedRole="admin"><AdminOrdersPage /></ProtectedRoute>} />
            <Route path="/admin/stock" element={<ProtectedRoute allowedRole="admin"><AdminStockPage /></ProtectedRoute>} />
            <Route path="/admin/prices" element={<ProtectedRoute allowedRole="admin"><AdminPricesPage /></ProtectedRoute>} />
            <Route path="/admin/feedback" element={<ProtectedRoute allowedRole="admin"><AdminFeedbackPage /></ProtectedRoute>} />
            <Route path="/admin/payment-settings" element={<ProtectedRoute allowedRole="admin"><AdminPaymentSettingsPage /></ProtectedRoute>} />
            <Route path="/admin/notifications" element={<ProtectedRoute allowedRole="admin"><AdminNotificationsPage /></ProtectedRoute>} />
            <Route path="/admin/profile" element={<ProtectedRoute allowedRole="admin"><AdminProfilePage /></ProtectedRoute>} />

            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </BrowserRouter>
      </SyncProvider>
    </AuthProvider>
  );
}
