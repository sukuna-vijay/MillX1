import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import {
  Home,
  Cpu,
  Boxes,
  IndianRupee,
  ClipboardList,
  MessageSquare,
  CreditCard,
  Bell,
  Menu,
  User as UserIcon,
  LogOut,
  X,
} from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useSync } from '../context/SyncContext';
import ConfirmModal from './ConfirmModal';
import apiClient, { resolveMediaUrl } from '../api/client';

export default function AdminLayout({ children, title }) {
  const { user, logout } = useAuth();
  const { syncTick, isOnline } = useSync();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);
  const [machineStats, setMachineStats] = useState({ active: 0, inactive: 0 });
  const [drawerOpen, setDrawerOpen] = useState(false);
  const [logoutConfirm, setLogoutConfirm] = useState(false);

  useEffect(() => {
    if (!user?.id) return;
    apiClient
      .get(`notifications/list.php?user_id=${user.id}`)
      .then((res) => {
        if (res.data?.status === 'success') {
          setUnreadCount(res.data.unread_count || 0);
        }
      })
      .catch(() => {});

    apiClient
      .get('admin/dashboard.php')
      .then((res) => {
        if (res.data?.status === 'success' && res.data?.data) {
          setMachineStats({
            active: res.data.data.active_machines ?? 0,
            inactive: res.data.data.inactive_machines ?? 0,
          });
        }
      })
      .catch(() => {});
  }, [user?.id, syncTick]);

  // Exact 3 bottom tabs from AdminMainActivity.java: Home, Profile, Feedback
  const bottomNavItems = [
    { to: '/admin/dashboard', label: 'Home', icon: Home },
    { to: '/admin/profile', label: 'Profile', icon: UserIcon },
    { to: '/admin/feedback', label: 'Feedback', icon: MessageSquare },
  ];

  // Exact menu items from AdminMenuActivity.java
  const menuItems = [
    { to: '/admin/dashboard', label: 'Home', icon: Home },
    { to: '/admin/machines', label: 'Machine', icon: Cpu },
    { to: '/admin/stock', label: 'Stock', icon: Boxes },
    { to: '/admin/prices', label: 'Price', icon: IndianRupee },
    { to: '/admin/orders', label: 'Orders', icon: ClipboardList },
    { to: '/admin/feedback', label: 'Feedback', icon: MessageSquare },
    { to: '/admin/payment-settings', label: 'Payment Settings', icon: CreditCard },
  ];

  const handleLogout = async () => {
    await logout();
    navigate('/role-selection', { replace: true });
  };

  return (
    <div className="app-shell admin-shell">
      <header className="admin-header-wave">
        <div className="admin-header-inner">
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <button
              type="button"
              className="icon-btn"
              onClick={() => setDrawerOpen(true)}
              aria-label="Open admin menu"
            >
              <Menu size={22} />
            </button>
            <div className="admin-brand-center" style={{ textAlign: 'left' }}>
              <h1>MillX</h1>
              <span>Smart Rice Mill</span>
            </div>
          </div>

          <nav className="admin-desktop-nav">
            {bottomNavItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                className={({ isActive }) => `admin-nav-pill ${isActive ? 'active' : ''}`}
              >
                {item.label}
              </NavLink>
            ))}
          </nav>

          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <span
              className="sync-indicator"
              style={{ background: 'rgba(255,255,255,0.18)', color: '#fff' }}
            >
              <span
                className="sync-dot"
                style={{ background: isOnline ? '#A7F3D0' : '#FEB2B2' }}
              />
              {isOnline ? 'Synced' : 'Offline'}
            </span>

            <button
              type="button"
              className="icon-btn"
              onClick={() => navigate('/admin/notifications')}
              aria-label="Admin Notifications"
            >
              <Bell size={22} />
              {unreadCount > 0 && <span className="badge-count">{unreadCount}</span>}
            </button>
          </div>
        </div>
      </header>

      {drawerOpen && (
        <div
          className="modal-backdrop"
          style={{ justifyContent: 'flex-start', padding: 0 }}
          onClick={() => setDrawerOpen(false)}
        >
          <div
            style={{
              width: 300,
              height: '100%',
              background: '#fff',
              padding: 24,
              display: 'flex',
              flexDirection: 'column',
              justifyContent: 'space-between',
              overflowY: 'auto',
            }}
            onClick={(e) => e.stopPropagation()}
          >
            <div>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 18 }}>
                <div className="brand-lockup">
                  <img src="/assets/ic_logo.png" alt="MillX" />
                  <span>MillX Menu</span>
                </div>
                <button type="button" className="icon-btn" onClick={() => setDrawerOpen(false)}>
                  <X size={20} />
                </button>
              </div>

              <div
                style={{
                  padding: 14,
                  borderRadius: 16,
                  background: '#EDF5E9',
                  marginBottom: 16,
                  display: 'flex',
                  alignItems: 'center',
                  gap: 12,
                  cursor: 'pointer',
                }}
                onClick={() => {
                  setDrawerOpen(false);
                  navigate('/admin/profile');
                }}
              >
                <img
                  src={resolveMediaUrl(user?.profile_image, '/assets/ic_logo_top.png')}
                  alt="Admin"
                  style={{ width: 46, height: 46, borderRadius: '50%', objectFit: 'cover' }}
                  onError={(e) => {
                    e.currentTarget.src = '/assets/ic_logo_top.png';
                  }}
                />
                <div style={{ minWidth: 0 }}>
                  <div style={{ fontWeight: 700, fontSize: 15 }}>{user?.name || 'Admin'}</div>
                  <div style={{ fontSize: 12, color: '#4F7E1C' }}>
                    Active: {machineStats.active} • Inactive: {machineStats.inactive}
                  </div>
                </div>
              </div>

              <div style={{ display: 'flex', flexDirection: 'column', gap: 4 }}>
                {menuItems.map((item) => {
                  const Icon = item.icon;
                  return (
                    <NavLink
                      key={item.to}
                      to={item.to}
                      onClick={() => setDrawerOpen(false)}
                      className={({ isActive }) => `desktop-nav-link ${isActive ? 'active' : ''}`}
                    >
                      <Icon size={18} />
                      <span>{item.label}</span>
                    </NavLink>
                  );
                })}
              </div>
            </div>

            <button
              type="button"
              className="btn btn-danger btn-block"
              style={{ marginTop: 16 }}
              onClick={() => {
                setDrawerOpen(false);
                setLogoutConfirm(true);
              }}
            >
              <LogOut size={18} />
              <span>Logout</span>
            </button>
          </div>
        </div>
      )}

      <main className="page-container">
        {title && (
          <div className="page-header">
            <h1 className="page-title">{title}</h1>
          </div>
        )}
        {children}
      </main>

      <nav className="bottom-nav admin-bottom-nav">
        {bottomNavItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.to}
              to={item.to}
              className={({ isActive }) => `bottom-nav-item ${isActive ? 'active' : ''}`}
            >
              <Icon size={20} />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>

      <ConfirmModal
        open={logoutConfirm}
        title="Logout"
        message="Are you sure you want to logout from MillX?"
        confirmText="Logout"
        danger
        onConfirm={handleLogout}
        onCancel={() => setLogoutConfirm(false)}
      />
    </div>
  );
}
