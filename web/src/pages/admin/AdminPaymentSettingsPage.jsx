import React, { useEffect, useState } from 'react';
import { Save, Upload, Trash2 } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import apiClient, { resolveMediaUrl } from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function AdminPaymentSettingsPage() {
  const { syncTick, triggerSync } = useSync();
  const [businessName, setBusinessName] = useState('M.R.R Rice Mill');
  const [upiId, setUpiId] = useState('');
  const [upiEnabled, setUpiEnabled] = useState(false);
  const [cashEnabled, setCashEnabled] = useState(true);
  const [qrPreview, setQrPreview] = useState('');
  const [qrFile, setQrFile] = useState(null);
  const [removeQr, setRemoveQr] = useState(false);
  const [saving, setSaving] = useState(false);
  const [msg, setMsg] = useState({ type: '', text: '' });

  useEffect(() => {
    apiClient
      .get('admin/payment_settings_get.php')
      .then((res) => {
        if (res.data?.status === 'success' && res.data?.settings) {
          const s = res.data.settings;
          setBusinessName(s.business_name || 'M.R.R Rice Mill');
          setUpiId(s.upi_id || '');
          setUpiEnabled(s.upi_enabled === 1);
          setCashEnabled(s.cash_enabled === 1);
          setQrPreview(s.qr_image ? resolveMediaUrl(s.qr_image) : '');
          setRemoveQr(false);
        }
      })
      .catch(() => {});
  }, [syncTick]);

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    setMsg({ type: '', text: '' });
    try {
      const fd = new FormData();
      fd.append('business_name', businessName.trim());
      fd.append('upi_id', upiId.trim());
      fd.append('upi_enabled', upiEnabled ? '1' : '0');
      fd.append('cash_enabled', cashEnabled ? '1' : '0');
      fd.append('remove_qr', removeQr ? '1' : '0');
      if (qrFile) fd.append('qr_image', qrFile);

      const res = await apiClient.post('admin/payment_settings_update.php', fd);
      if (res.data?.status === 'success') {
        setMsg({ type: 'success', text: res.data.message || 'Settings saved!' });
        setQrFile(null);
        triggerSync();
      } else {
        setMsg({ type: 'error', text: res.data?.message || 'Failed to save settings' });
      }
    } catch (err) {
      setMsg({ type: 'error', text: err.response?.data?.message || 'Failed to update settings' });
    } finally {
      setSaving(false);
    }
  };

  return (
    <AdminLayout>
      <div style={{ maxWidth: 620, margin: '0 auto' }}>
        <div className="page-header">
          <div>
            <h1 className="page-title">Payment & UPI Settings</h1>
            <p className="page-subtitle">Configure merchant UPI ID, QR code, and cash payment options.</p>
          </div>
        </div>

        <div className="card">
          {msg.text && <div className={`alert ${msg.type === 'success' ? 'alert-success' : 'alert-error'}`}>{msg.text}</div>}

          <form onSubmit={handleSave}>
            <div className="form-group">
              <label className="form-label">Business / Account Holder Name</label>
              <input className="form-input" value={businessName} onChange={(e) => setBusinessName(e.target.value)} required />
            </div>

            <div className="form-group">
              <label className="form-label">Merchant UPI ID</label>
              <input className="form-input" placeholder="e.g. millx@okaxis" value={upiId} onChange={(e) => setUpiId(e.target.value)} />
            </div>

            <div style={{ display: 'flex', gap: 16, marginBottom: 18 }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, cursor: 'pointer' }}>
                <input type="checkbox" checked={cashEnabled} onChange={(e) => setCashEnabled(e.target.checked)} />
                Enable Cash Payment
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, cursor: 'pointer' }}>
                <input type="checkbox" checked={upiEnabled} onChange={(e) => setUpiEnabled(e.target.checked)} />
                Enable Google Pay / UPI
              </label>
            </div>

            <div className="form-group">
              <label className="form-label">Merchant QR Code Image</label>
              {qrPreview && !removeQr && (
                <div style={{ marginBottom: 10, display: 'flex', alignItems: 'center', gap: 12 }}>
                  <img src={qrPreview} alt="QR" style={{ width: 120, height: 120, objectFit: 'contain', borderRadius: 12, border: '1px solid #e2e8f0' }} />
                  <button
                    type="button"
                    className="btn btn-danger btn-sm"
                    onClick={() => {
                      setRemoveQr(true);
                      setQrPreview('');
                      setQrFile(null);
                    }}
                  >
                    <Trash2 size={14} /> Remove QR
                  </button>
                </div>
              )}
              <label className="btn btn-outline btn-block" style={{ cursor: 'pointer' }}>
                <Upload size={16} /> {qrFile ? qrFile.name : 'Upload New QR Image'}
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  style={{ display: 'none' }}
                  onChange={(e) => {
                    const f = e.target.files?.[0];
                    if (f) {
                      setQrFile(f);
                      setQrPreview(URL.createObjectURL(f));
                      setRemoveQr(false);
                    }
                  }}
                />
              </label>
            </div>

            <button type="submit" className="btn btn-primary btn-block" disabled={saving}>
              <Save size={16} /> {saving ? 'Saving...' : 'Save Payment Settings'}
            </button>
          </form>
        </div>
      </div>
    </AdminLayout>
  );
}
