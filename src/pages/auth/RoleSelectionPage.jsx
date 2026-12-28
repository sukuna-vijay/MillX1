import React from 'react';
import { useNavigate } from 'react-router-dom';
import { User, ShieldCheck, ChevronRight } from 'lucide-react';

export default function RoleSelectionPage() {
  const navigate = useNavigate();

  return (
    <div className="auth-page" style={{ background: '#F8F9FA' }}>
      <div style={{ textAlign: 'center', marginBottom: 32 }}>
        <div
          style={{
            width: 72,
            height: 72,
            borderRadius: 20,
            background: '#4F7E1C',
            display: 'inline-flex',
            alignItems: 'center',
            justifyContent: 'center',
            boxShadow: '0 8px 20px rgba(79,126,28,0.28)',
            marginBottom: 12,
            padding: 12,
          }}
        >
          <img src="/assets/ic_logo_top.png" alt="Smart Mill" style={{ width: '100%', height: '100%', objectFit: 'contain' }} />
        </div>
        <div style={{ fontSize: 22, fontWeight: 800, color: '#1A1C1E' }}>Smart Mill</div>
        <h1 style={{ margin: '28px 0 8px', fontSize: 30, fontWeight: 800, color: '#1A1C1E' }}>Select Your Role</h1>
        <p style={{ margin: 0, color: '#74777F', fontSize: 15 }}>Choose your access level to continue.</p>
      </div>

      <div style={{ width: '100%', maxWidth: 460, display: 'flex', flexDirection: 'column', gap: 16 }}>
        <div
          className="card card-interactive"
          onClick={() => navigate('/login/user')}
          style={{ display: 'flex', alignItems: 'center', gap: 16, padding: 22 }}
        >
          <div
            style={{
              width: 56,
              height: 56,
              borderRadius: '50%',
              background: '#E3F2FD',
              color: '#2196F3',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <User size={28} />
          </div>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: 18, fontWeight: 700, color: '#1A1C1E' }}>Regular User</div>
            <div style={{ fontSize: 13, color: '#74777F', marginTop: 4 }}>
              Check machine status, milling rates, stock & book orders
            </div>
          </div>
          <ChevronRight size={22} color="#74777F" />
        </div>

        <div
          className="card card-interactive"
          onClick={() => navigate('/login/admin')}
          style={{ display: 'flex', alignItems: 'center', gap: 16, padding: 22 }}
        >
          <div
            style={{
              width: 56,
              height: 56,
              borderRadius: '50%',
              background: '#EDF5E9',
              color: '#4F7E1C',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <ShieldCheck size={28} />
          </div>
          <div style={{ flex: 1 }}>
            <div style={{ fontSize: 18, fontWeight: 700, color: '#1A1C1E' }}>Administrator</div>
            <div style={{ fontSize: 13, color: '#74777F', marginTop: 4 }}>
              Manage machines, stock, prices, orders & UPI verification
            </div>
          </div>
          <ChevronRight size={22} color="#74777F" />
        </div>
      </div>
    </div>
  );
}
