import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Save, LogOut, Camera } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import apiClient, { resolveMediaUrl } from '../../api/client';
import { useAuth } from '../../context/AuthContext';

export default function AdminProfilePage() {
  const { user, updateUser, logout } = useAuth();
  const navigate = useNavigate();

  const [name, setName] = useState(user?.name || '');
  const [email, setEmail] = useState(user?.email || '');
  const [phone, setPhone] = useState(user?.phone || '');
  const [address, setAddress] = useState(user?.address || '');
  const [imageFile, setImageFile] = useState(null);
  const [preview, setPreview] = useState('');
  const [saving, setSaving] = useState(false);
  const [msg, setMsg] = useState({ type: '', text: '' });

  useEffect(() => {
    apiClient.get('admin/profile_get.php').then((res) => {
      if (res.data?.status === 'success' && res.data?.data) {
        const d = res.data.data;
        setName(d.name || '');
        setEmail(d.email || '');
        setPhone(d.phone || '');
        setAddress(d.address || '');
        updateUser(d);
      }
    }).catch(() => {});
  }, []);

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
        setMsg({ type: 'success', text: 'Admin profile updated successfully' });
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
    <AdminLayout>
      <div style={{ maxWidth: 580, margin: '0 auto' }}>
        <div className="page-header">
          <div>
            <h1 className="page-title">Admin Profile</h1>
            <p className="page-subtitle">Manage administrator account details.</p>
          </div>
          <button
            type="button"
            className="btn btn-danger btn-sm"
            onClick={async () => {
              await logout();
              navigate('/role-selection');
            }}
          >
            <LogOut size={15} /> Logout
          </button>
        </div>

        <div className="card">
          <div style={{ display: 'flex', alignItems: 'center', gap: 16, marginBottom: 22 }}>
            <img
              src={preview || resolveMediaUrl(user?.profile_image, '/assets/ic_logo_top.png')}
              alt={name}
              style={{ width: 76, height: 76, borderRadius: '50%', objectFit: 'cover', border: '3px solid #EDF5E9' }}
              onError={(e) => {
                e.currentTarget.src = '/assets/ic_logo_top.png';
              }}
            />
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

          {msg.text && <div className={`alert ${msg.type === 'success' ? 'alert-success' : 'alert-error'}`}>{msg.text}</div>}

          <form onSubmit={handleSave}>
            <div className="form-group">
              <label className="form-label">Name</label>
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
    </AdminLayout>
  );
}
