import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Mail, ArrowLeft } from 'lucide-react';
import apiClient from '../../api/client';

export default function ForgotPasswordPage() {
  const navigate = useNavigate();
  const [email, setEmail] = useState('');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const handleSubmit = async (e) => {
    e.preventDefault();
    setError('');
    setLoading(true);
    try {
      const res = await apiClient.post('auth/forgot_password.php', { email: email.trim() });
      if (res.data?.success) {
        navigate(`/verify-otp?mode=reset&email=${encodeURIComponent(email.trim())}`);
      } else {
        setError(res.data?.message || 'Unable to send OTP');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Email address not found');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card">
        <button type="button" className="btn btn-outline btn-sm" style={{ marginBottom: 14 }} onClick={() => navigate(-1)}>
          <ArrowLeft size={16} /> Back
        </button>

        <h2 style={{ margin: 0, fontSize: 26, fontWeight: 800 }}>Forgot Password</h2>
        <p style={{ margin: '8px 0 24px', color: '#718096', fontSize: 14 }}>
          Enter your registered email address to receive a 6-digit password reset OTP.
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

          <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
            {loading ? 'Sending OTP...' : 'Send Reset OTP'}
          </button>
        </form>
      </div>
    </div>
  );
}
