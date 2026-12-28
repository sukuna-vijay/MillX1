import React, { useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../../context/AuthContext';

export default function SplashPage() {
  const { isAuthenticated, role } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    const timer = setTimeout(() => {
      if (isAuthenticated) {
        navigate(role === 'admin' ? '/admin/dashboard' : '/user/home', { replace: true });
      } else {
        navigate('/role-selection', { replace: true });
      }
    }, 900);
    return () => clearTimeout(timer);
  }, [isAuthenticated, role, navigate]);

  return (
    <div
      style={{
        minHeight: '100vh',
        background: '#ffffff',
        display: 'flex',
        flexDirection: 'column',
        alignItems: 'center',
        justifyContent: 'center',
        gap: 24,
      }}
    >
      <div
        style={{
          width: 150,
          height: 150,
          borderRadius: 36,
          background: '#EDF5E9',
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'center',
          padding: 24,
          boxShadow: '0 10px 30px rgba(79, 126, 28, 0.14)',
        }}
      >
        <img src="/assets/ic_logo.png" alt="MillX" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
      </div>
      <div style={{ textAlign: 'center' }}>
        <h1 style={{ margin: 0, fontSize: 32, fontWeight: 800, color: '#2D3E33' }}>MillX</h1>
        <p style={{ margin: '6px 0 0', color: '#667D6F', fontSize: 14 }}>Digital Control for Smart Milling</p>
      </div>
    </div>
  );
}
