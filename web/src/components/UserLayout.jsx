import React, { useEffect, useState } from 'react';
import { NavLink, useNavigate } from 'react-router-dom';
import { Activity, ShoppingBag, ClipboardList, User as UserIcon, Bell } from 'lucide-react';
import { useAuth } from '../context/AuthContext';
import { useSync } from '../context/SyncContext';
import apiClient, { resolveMediaUrl } from '../api/client';

export default function UserLayout({ children, title }) {
  const { user } = useAuth();
  const { syncTick, isOnline } = useSync();
  const navigate = useNavigate();
  const [unreadCount, setUnreadCount] = useState(0);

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
  }, [user?.id, syncTick]);

  // Exact 4 tabs from Android MainActivity.java / activity_main.xml
  const navItems = [
    { to: '/user/home', label: 'Home', icon: Activity },
    { to: '/user/products', label: 'Products', icon: ShoppingBag },
    { to: '/user/orders', label: 'My Order', icon: ClipboardList },
    { to: '/user/profile', label: 'Profile', icon: UserIcon },
  ];

  return (
    <div className="app-shell">
      <header className="user-topbar">
        <div className="user-topbar-inner">
          <NavLink to="/user/home" className="brand-lockup">
            <img src="/assets/ic_logo.png" alt="Smart Mill" />
            <span>Smart Mill</span>
          </NavLink>

          <nav className="desktop-nav">
            {navItems.map((item) => {
              const Icon = item.icon;
              return (
                <NavLink
                  key={item.to}
                  to={item.to}
                  className={({ isActive }) => `desktop-nav-link ${isActive ? 'active' : ''}`}
                >
                  <Icon size={16} />
                  <span>{item.label}</span>
                </NavLink>
              );
            })}
          </nav>

          <div className="topbar-actions">
            <span className="sync-indicator" title={isOnline ? 'Synced with MillX Server' : 'Offline'}>
              <span className="sync-dot" style={{ background: isOnline ? '#4F7E1C' : '#E53E3E' }} />
              {isOnline ? 'Synced' : 'Offline'}
            </span>

            <button
              type="button"
              className="icon-btn"
              onClick={() => navigate('/user/notifications')}
              aria-label="Notifications"
            >
              <Bell size={22} />
              {unreadCount > 0 && <span className="badge-count">{unreadCount}</span>}
            </button>

            <button
              type="button"
              className="avatar-btn"
              onClick={() => navigate('/user/profile')}
              aria-label="Profile"
            >
              <img
                src={resolveMediaUrl(user?.profile_image, '/assets/ic_logo_top.png')}
                alt={user?.name || 'User'}
                onError={(e) => {
                  e.currentTarget.src = '/assets/ic_logo_top.png';
                }}
              />
            </button>
          </div>
        </div>
      </header>

      <main className="page-container">
        {title && (
          <div className="page-header">
            <h1 className="page-title">{title}</h1>
          </div>
        )}
        {children}
      </main>

      <nav className="bottom-nav user-bottom-nav">
        {navItems.map((item) => {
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
    </div>
  );
}
