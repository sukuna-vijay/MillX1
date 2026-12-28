import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Save, LogOut, Camera, ClipboardList, MessageSquare } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient, { resolveMediaUrl } from '../../api/client';
import { useAuth } from '../../context/AuthContext';

export default function UserProfilePage() {
  const { user, updateUser, logout } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState(user?.name || '');
  const [email, setEmail] = useState(user?.email || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [address, setAddress] = useState(user?.address || '');
  const [imageFile, setImageFile] = useState(null);
  const [preview, setPreview] = useState('');
  const [saving, setSaving] = useState(false);
  const [logoutConfirm, setLogoutConfirm] = useState(false);
  const [msg, setMsg] = useState({ type: '', text: '' });

  useEffect(() => {
    if (!user?.id) return;
    apiClient
      .get(`user/profile_get.php?user_id=${user.id}`)
      .then((res) => {
        if (res.data?.status === 'success' && res.data?.data) {
          const d = res.data.data;
          setName(d.name || '');
          setEmail(d.email || '');
          setPhone(d.phone || '');
          setAddress(d.address || '');
          updateUser(d);
        }
      })
      .catch(() => {});
  }, [user?.id]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setMsg({ type: '', text: '' });
    try {
      const fd = new FormData();
      fd.append('user_id', String(user.id));
      fd.append('name', name.trim());
      fd.append('email', email.trim());
      fd.append('phone', phone.trim());
      fd.append('address', address.trim());
      if (imageFile) fd.append('image', imageFile);

      const res = await apiClient.post('user/profile_update.php', fd);
      if (res.data?.status === 'success') {
        if (res.data.data) updateUser(res.data.data);
        setMsg({ type: 'success', text: 'Profile updated successfully' });
      } else {
        setMsg({ type: 'error', text: res.data?.message || 'Update failed' });
      }
    } catch (err) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to update profile' });
    } finally {
      setSaving(false);
    }
  };

  return (
    <UserLayout>
      <div style={{ maxWidth: 580, margin: '0 auto' }}>
        <div className="page-header">
          <div>
            <h1 className="page-title">Profile</h1>
            <p className="page-subtitle">Manage your MillX account, order history, and feedback.</p>
          </div>
          <button type="button" className="btn btn-danger btn-sm" onClick={() => setLogoutConfirm(true)}>
            <LogOut size={15} /> Logout
          </button>
        </div>

        <div className="card" style={{ marginBottom: 16 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 20 }}>
            <img
              src={preview || resolveMediaUrl(user?.profile_image, '/assets/ic_logo_top.png')}
              alt={name}
              style={{ width: 76, height: 76, borderRadius: '50%', objectFit: 'cover', border: '3px solid #EDF5E9' }}
              onError={(e) => {
                e.currentTarget.src = '/assets/ic_logo_top.png';
              }}
            />
            <div style={{ flex: 1 }}>
              <div style={{ fontWeight: 800, fontSize: 18 }}>{name || 'User'}</div>
              <div style={{ fontSize: 13, color: '#718096', marginBottom: 8 }}>{phone}</div>
              <label className="btn btn-secondary btn-sm" style={{ cursor: 'pointer' }}>
                <Camera size={15} /> Change Photo
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  style={{ display: 'none' }}
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) {
                      setImageFile(f);
                      setPreview(URL.createObjectURL(f));
                    }
                  }}
                />
              </label>
            </div>
          </div>

          <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10, marginBottom: 20 }}>
            <button type="button" className="btn btn-outline" onClick={() => navigate('/user/orders')}>
              <ClipboardList size={16} /> Order History
            </button>
            <button type="button" className="btn btn-outline" onClick={() => navigate('/user/feedback?type=app')}>
              <MessageSquare size={16} /> Send Feedback
            </button>
          </div>

          {msg.text && <div className={`alert ${msg.type === 'success' ? 'alert-success' : 'alert-error'}`}>{msg.text}</div>}

          <form onSubmit={handleSave}>
            <div className="form-group">
              <label className="form-label">Full Name</label>
              <input className="form-input" value={name} onChange={(e) => setName(e.target.value)} required />
            </div>
            <div className="form-group">
              <label className="form-label">Email</label>
              <input type="email" className="form-input" value={email} onChange={(e) => setEmail(e.target.value)} required />
            </div>
            <div className="form-group">
              <label className="form-label">Phone</label>
              <input className="form-input" value={phone} onChange={(e) => setPhone(e.target.value)} />
            </div>
            <div className="form-group">
              <label className="form-label">Address</label>
              <textarea className="form-textarea" rows={3} value={address} onChange={(e) => setAddress(e.target.value)} />
            </div>
            <button type="submit" className="btn btn-primary btn-block" disabled={saving}>
              <Save size={16} /> {saving ? 'Saving...' : 'Save Changes'}
            </button>
          </form>
        </div>
      </div>

      <ConfirmModal
        open={logoutConfirm}
        title="Logout"
        message="Are you sure you want to logout from MillX?"
        confirmText="Logout"
        danger
        onConfirm={async () => {
          await logout();
          navigate('/role-selection', { replace: true });
        }}
        onCancel={() => setLogoutConfirm(false)}
      />
    </UserLayout>
  );
}
