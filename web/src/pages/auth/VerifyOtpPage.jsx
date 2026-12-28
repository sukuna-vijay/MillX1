import React, { useState, useRef, useEffect } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { ArrowLeft, ShieldCheck } from 'lucide-react';
import apiClient from '../../api/client';

export default function VerifyOtpPage() {
  const [searchParams] = useSearchParams();
  const mode = searchParams.get('mode') || 'signup'; // 'signup' or 'reset'
  const email = searchParams.get('email') || '';
  const navigate = useNavigate();

  const [digits, setDigits] = useState(['', '', '', '', '', '']);
  const [loading, setLoading] = useState(false);
  const [resending, setResending] = useState(false);
  const [cooldown, setCooldown] = useState(30);
  const [error, setError] = useState('');
  const [info, setInfo] = useState('');
  const inputRefs = useRef([]);

  useEffect(() => {
    if (cooldown <= 0) return;
    const t = setTimeout(() => setCooldown((c) => c - 1), 1000);
    return () => clearTimeout(t);
  }, [cooldown]);

  const handleChange = (idx, val) => {
    const clean = val.replace(/\D/g, '').slice(-1);
    const next = [...digits];
    next[idx] = clean;
    setDigits(next);
    if (clean && idx < 5) {
      inputRefs.current[idx + 1]?.focus();
    }
  };

  const handleKeyDown = (idx, e) => {
    if (e.key === 'Backspace' && !digits[idx] && idx > 0) {
      inputRefs.current[idx - 1]?.focus();
    }
  };

  const handleVerify = async (e) => {
    e.preventDefault();
    const otp = digits.join('');
    if (otp.length !== 6) {
      setError('Please enter the 6-digit OTP code.');
      return;
    }
    setError('');
    setInfo('');
    setLoading(true);
    try {
      const endpoint = mode === 'reset' ? 'auth/verify_otp.php' : 'auth/verify_signup_otp.php';
      const res = await apiClient.post(endpoint, { email, otp });
      if (res.data?.success) {
        if (mode === 'reset') {
          navigate(`/reset-password?email=${encodeURIComponent(email)}&otp=${encodeURIComponent(otp)}`);
        } else {
          navigate('/login/user', { replace: true });
        }
      } else {
        setError(res.data?.message || 'OTP verification failed');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid or expired OTP');
    } finally {
      setLoading(false);
    }
  };

  const handleResend = async () => {
    if (cooldown > 0 || resending) return;
    setResending(true);
    setError('');
    setInfo('');
    try {
      const res = await apiClient.post('auth/resend_otp.php', {
        email,
        type: mode === 'reset' ? 'reset' : 'signup',
      });
      if (res.data?.success) {
        setInfo(res.data.message || 'New OTP sent to your email.');
        setCooldown(30);
      } else {
        setError(res.data?.message || 'Could not resend OTP');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to resend OTP');
    } finally {
      setResending(false);
    }
  };

  return (
    <div className="auth-page">
      <div className="auth-card" style={{ textAlign: 'center' }}>
        <div style={{ display: 'flex', justifyContent: 'flex-start', marginBottom: 12 }}>
          <button type="button" className="btn btn-outline btn-sm" onClick={() => navigate(-1)}>
            <ArrowLeft size={16} /> Back
          </button>
        </div>

        <div
          style={{
            width: 60,
            height: 60,
            borderRadius: '50%',
            background: '#EDF5E9',
            color: '#4F7E1C',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            marginBottom: 14,
          }}
        >
          <ShieldCheck size={30} />
        </div>

        <h2 style={{ margin: 0, fontSize: 24, fontWeight: 800 }}>Verify Email OTP</h2>
        <p style={{ margin: '8px 0 0', color: '#718096', fontSize: 14 }}>
          Enter the 6-digit code sent to <strong>{email}</strong>
        </p>

        {error && <div className="alert alert-error" style={{ marginTop: 16 }}>{error}</div>}
        {info && <div className="alert alert-success" style={{ marginTop: 16 }}>{info}</div>}

        <form onSubmit={handleVerify}>
          <div className="otp-input-row">
            {digits.map((d, i) => (
              <input
                key={i}
                ref={(el) => (inputRefs.current[i] = el)}
                type="text"
                inputMode="numeric"
                maxLength={1}
                className="otp-box"
                value={d}
                onChange={(e) => handleChange(i, e.target.value)}
                onKeyDown={(e) => handleKeyDown(i, e)}
              />
            ))}
          </div>

          <button type="submit" className="btn btn-primary btn-block" disabled={loading}>
            {loading ? 'Verifying...' : 'Verify Code'}
          </button>
        </form>

        <div style={{ marginTop: 18, fontSize: 14, color: '#718096' }}>
          Didn&apos;t receive the code?{' '}
          <button
            type="button"
            onClick={handleResend}
            disabled={cooldown > 0 || resending}
            style={{
              background: 'none',
              border: 'none',
              color: cooldown > 0 ? '#A0AEC0' : '#4F7E1C',
              fontWeight: 700,
              padding: 0,
            }}
          >
            {cooldown > 0 ? `Resend in ${cooldown}s` : resending ? 'Sending...' : 'Resend OTP'}
          </button>
        </div>
      </div>
    </div>
  );
}
