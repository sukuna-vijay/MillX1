import React, { useEffect, useRef } from 'react';
import { useNavigate } from 'react-router-dom';
import lottie from 'lottie-web';
import { useAuth } from '../../context/AuthContext';

export default function SplashPage() {
  const { isAuthenticated, role } = useAuth();
  const navigate = useNavigate();
  const containerRef = useRef(null);

  useEffect(() => {
    if (!containerRef.current) return;
    const anim = lottie.loadAnimation({
      container: containerRef.current,
      renderer: 'svg',
      loop: true,
      autoplay: true,
      path: '/assets/splash_lottie.json',
    });
    return () => anim.destroy();
  }, []);

  useEffect(() => {
    const timer = setTimeout(() => {
      if (isAuthenticated) {
        navigate(role === 'admin' ? '/admin/dashboard' : '/user/home', { replace: true });
      } else {
        navigate('/role-selection', { replace: true });
      }
    }, 2000);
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
      }}
    >
      <div
        ref={containerRef}
        aria-label="MillX Splash Animation"
        style={{ width: 280, height: 280, maxWidth: '80vw', maxHeight: '80vw' }}
      />
    </div>
  );
}
