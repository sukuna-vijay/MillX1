import React, { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { User, Mail, Phone, Lock, ArrowLeft } from 'lucide-react';
import apiClient from '../../api/client';

export default function SignUpPage() {
  const navigate = useNavigate();
  const [name, setName] = useState('');
  const [email, setEmail] = useState('');
  const [phone, setPhone] = useState('');
  const [password, setPassword] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post('auth/signup.php', {
        name: name.trim(),
        email: email.trim(),
        phone: phone.trim(),
        password: password.trim(),
      });
      if (res.data?.status === 'success') {
        navigate(`/verify-otp?mode=signup&email=${encodeURIComponent(email.trim())}`);
      } else {
        setError(res.data?.message || 'Signup failed');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to register. Please try again.');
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
          <div style={{ fontSize: 13, color: '#667D6F' }}>Create your customer account</div>
        </div>
      </div>

      <div className="auth-card">
        <button type="button" className="btn btn-outline btn-sm" style={{ marginBottom: 14 }} onClick={() => navigate('/login/user')}>
          <ArrowLeft size={16} /> Back to Login
        </button>

        <h2 style={{ margin: 0, fontSize: 26, fontWeight: 800 }}>Sign Up</h2>
        <p style={{ margin: '6px 0 20px', color: '#718096', fontSize: 14 }}>
          We&apos;ll send a 6-digit OTP to verify your email address.
        </p>

        {error && <div className="alert alert-error">{error}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-group">
            <label className="form-label">Full Name</label>
            <div className="input-with-icon">
              <User size={18} className="input-icon" />
              <input className="form-input" placeholder="Enter your name" value={name} onChange={(e) => setName(e.target.value)} required />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Email Address</label>
            <div className="input-with-icon">
              <Mail size={18} className="input-icon" />
              <input type="email" className="form-input" placeholder="Enter your email" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Phone Number</label>
            <div className="input-with-icon">
              <Phone size={18} className="input-icon" />
              <input type="tel" className="form-input" placeholder="Enter phone number" value={phone} onChange={(e) => setPhone(e.target.value)} required />
            </div>
          </div>

          <div className="form-group">
            <label className="form-label">Password (min 6 chars)</label>
            <div className="input-with-icon">
              <Lock size={18} className="input-icon" />
              <input type="password" className="form-input" placeholder="Create password" value={password} onChange={(e) => setPassword(e.target.value)} minLength={6} required />
            </div>
          </div>

          <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
            {loading ? 'Sending OTP...' : 'Create Account'}
          </button>
        </form>

        <div style={{ textAlign: 'center', marginTop: 18, fontSize: 14 }}>
          Already have an account?{' '}
          <Link to="/login/user" style={{ color: '#4F7E1C', fontWeight: 700 }}>
            Sign In
          </Link>
        </div>
      </div>
    </div>
  );
}
