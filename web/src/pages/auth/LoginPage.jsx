import React, { useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { Mail, Lock, ArrowLeft, Eye, EyeOff } from 'lucide-react';
import apiClient from '../../api/client';
import { useAuth } from '../../context/AuthContext';

export default function LoginPage() {
  const { roleType } = useParams();
  const isAdminLogin = roleType === 'admin';
  const navigate = useNavigate();
  const { createSession } = useAuth();

  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [showPass, setShowPass] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    if (!email.trim() || !password.trim()) {
      setError('Email and password are required');
      return;
    }
    setLoading(true);
    try {
      const res = await apiClient.post('auth/login.php', {
        email: email.trim(),
        password: password.trim(),
      });
      const data = res.data;
      if (data?.status === 'success' && data?.token && data?.user) {
        const userRole = data.user.role || 'user';
        if (isAdminLogin && userRole !== 'admin') {
          setError('Access denied. This account does not have Administrator privileges.');
          setLoading(false);
          return;
        }
        createSession(data.token, data.user);
        navigate(userRole === 'admin' ? '/admin/dashboard' : '/user/home', { replace: true });
      } else {
        setError(data?.message || 'Invalid login credentials');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to connect to MillX server');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-header">
        <img src="/assets/ic_logo_top.png" alt="Smart Mill" />
        <div>
          <div style={{ fontSize: 30, fontWeight: 800, color: '#2D3E33', lineHeight: 1.1 }}>Smart Mill</div>
          <div style={{ fontSize: 13, color: '#667D6F' }}>Digital Control for Smart Milling</div>
        </div>
      </div>

      <div className="auth-card">
        <button
          type="button"
          className="btn btn-outline btn-sm"
          style={{ marginBottom: 16 }}
          onClick={() => navigate('/role-selection')}
        >
          <ArrowLeft size={16} /> Back
        </button>

        <h2 style={{ margin: 0, fontSize: 28, fontWeight: 800, color: '#1A1C19' }}>Welcome Back 👋</h2>
        <p style={{ margin: '6px 0 24px', color: '#414941', fontSize: 15 }}>
          {isAdminLogin ? 'Administrator login to continue' : 'User login to continue'}
        </p>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">Email Address</label>
            <div className="input-with-icon">
              <Mail size={18} className="input-icon" />
              <input
                type="email"
                className="form-input"
                placeholder="Enter your email"
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                required
              />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Password</label>
            <div className="input-with-icon">
              <Lock size={18} className="input-icon" />
              <input
                type={showPass ? 'text' : 'password'}
                className="form-input"
                style={{ paddingRight: 42 }}
                placeholder="Enter your password"
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                required
              />
              <button
                type="button"
                onClick={() => setShowPass((v) => !v)}
                style={{
                  position: 'absolute',
                  right: 12,
                  top: '50%',
                  transform: 'translateY(-50%)',
                  background: 'none',
                  border: 'none',
                  color: '#717971',
                }}
                aria-label="Toggle password visibility"
              >
                {showPass ? <EyeOff size={18} /> : <Eye size={18} />}
              </button>
            </div>
          </div>

          <div style={{ display: 'flex', justifyContent: 'flex-end', marginBottom: 20 }}>
            <Link to="/forgot-password" style={{ fontSize: 14, fontWeight: 600, color: '#4F7E1C' }}>
              Forgot Password?
            </Link>
          </div>

          <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
            {loading ? 'Signing in...' : isAdminLogin ? 'Admin Sign In' : 'Sign In'}
          </button>
        </form>

        {!isAdminLogin && (
          <div style={{ textAlign: 'center', marginTop: 22, fontSize: 14, color: '#414941' }}>
            Don&apos;t have an account?{' '}
            <Link to="/signup" style={{ color: '#4F7E1C', fontWeight: 700 }}>
              Create Account
            </Link>
          </div>
        )}
      </div>
    </div>
  );
}
