import React, { useEffect, useState } from 'react';
import { Plus, Edit2, Trash2 } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient, { resolveMediaUrl, getMachineFallbackImage, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

function isMachineAvailable(status = '') {
  const s = status.trim().toLowerCase();
  return s === 'available' || s === 'running' || s === 'active';
}

export default function AdminMachinesPage() {
  const { syncTick, triggerSync } = useSync();
  const [machines, setMachines] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const [name, setName] = useState('');
  const [status, setStatus] = useState('Running'); // 'Running' => Available, 'Stopped' => Not Available
  const [minCap, setMinCap] = useState('0');
  const [maxCap, setMaxCap] = useState('100');
  const [unit, setUnit] = useState('KG/HR');
  const [description, setDescription] = useState('');
  const [imageFile, setImageFile] = useState(null);
  const [machineProducts, setMachineProducts] = useState([]);
  const [saving, setSaving] = useState(false);
  const [feedback, setFeedback] = useState({ type: '', text: '' });

  useEffect(() => {
    apiClient
      .get('admin/machines_list.php')
      .then((res) => {
        if (Array.isArray(res.data)) setMachines(res.data);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  const openAdd = () => {
    setEditing(null);
    setName('');
    setStatus('Running');
    setMinCap('0');
    setMaxCap('100');
    setUnit('KG/HR');
    setDescription('');
    setImageFile(null);
    setMachineProducts([]);
    setModalOpen(true);
  };

  const openEdit = (m) => {
    setEditing(m);
    setName(m.machine_name || m.name || '');
    setStatus(isMachineAvailable(m.machine_status || m.status) ? 'Running' : 'Stopped');
    setMinCap(String(m.min_capacity ?? '0'));
    setMaxCap(String(m.max_capacity ?? '100'));
    setUnit(m.unit || 'KG/HR');
    setDescription(m.description || '');
    setImageFile(null);
    setMachineProducts([]);
    apiClient
      .get(`admin/price_list.php?machine_id=${m.id}`)
      .then((r) => Array.isArray(r.data) && setMachineProducts(r.data))
      .catch(() => {});
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    if (saving) return;
    setSaving(true);
    setFeedback({ type: '', text: '' });
    try {
      const fd = new FormData();
      if (editing) fd.append('id', String(editing.id));
      fd.append('name', name.trim());
      fd.append('status', status);
      fd.append('min', minCap);
      fd.append('max', maxCap);
      fd.append('unit', unit);
      fd.append('description', description);
      if (imageFile) fd.append('image', imageFile);

      const endpoint = editing ? 'admin/machine_update.php' : 'admin/machine_add.php';
      const res = await apiClient.post(endpoint, fd);
      if (res.data?.status === 'error') {
        setFeedback({ type: 'error', text: res.data.message || 'Failed to save machine' });
        return;
      }
      setModalOpen(false);
      setFeedback({ type: 'success', text: res.data?.message || 'Machine saved successfully' });
      triggerSync();
    } catch (err) {
      setFeedback({ type: 'error', text: err.response?.data?.message || err.message || 'Request failed. Please retry.' });
    } finally {
      setSaving(false);
    }
  };

  const handleQuickStatus = async (m, backendStatus) => {
    if (saving) return;
    setSaving(true);
    setFeedback({ type: '', text: '' });
    try {
      const res = await apiClient.post('admin/machine_status_update.php', {
        id: String(m.id),
        status: backendStatus,
      });
      if (res.data?.status === 'error') {
        setFeedback({ type: 'error', text: res.data.message || 'Status update failed' });
        return;
      }
      setFeedback({ type: 'success', text: 'Machine status updated' });
      triggerSync();
    } catch (err) {
      setFeedback({ type: 'error', text: err.response?.data?.message || err.message || 'Status update failed' });
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget || saving) return;
    setSaving(true);
    setFeedback({ type: '', text: '' });
    try {
      const res = await apiClient.post('admin/machine_delete.php', { id: Number(deleteTarget.id) });
      if (res.data?.status === 'error') {
        setFeedback({ type: 'error', text: res.data.message || 'Delete failed' });
        return;
      }
      setFeedback({ type: 'success', text: 'Machine deleted successfully' });
      triggerSync();
    } catch (err) {
      setFeedback({ type: 'error', text: err.response?.data?.message || err.message || 'Delete failed' });
    } finally {
      setSaving(false);
      setDeleteTarget(null);
    }
  };

  return (
    <AdminLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Machine Management</h1>
          <p className="page-subtitle">Manage machines and availability status.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openAdd}>
          <Plus size={18} /> Add Machine
        </button>
      </div>

      {feedback.text && (
        <div className={`alert ${feedback.type === 'success' ? 'alert-success' : 'alert-error'}`}>
          {feedback.text}
        </div>
      )}

      {loading ? (
        <div className="card">Loading machines...</div>
      ) : (
        <div className="grid-3">
          {machines.map((m) => {
            const mName = m.machine_name || m.name;
            const avail = isMachineAvailable(m.machine_status || m.status);
            return (
              <div key={m.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                  <img
                    src={resolveMediaUrl(m.image || m.machine_image, getMachineFallbackImage(mName))}
                    alt={mName}
                    style={{ width: 64, height: 64, borderRadius: 14, objectFit: 'cover' }}
                  />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: 16 }}>{mName}</div>
                    <div style={{ marginTop: 4 }}>
                      <span className={`status-pill ${avail ? 'status-available' : 'status-unavailable'}`}>
                        {avail ? 'Available' : 'Not Available'}
                      </span>
                    </div>
                  </div>
                </div>

                <div style={{ display: 'flex', gap: 8 }}>
                  <button
                    type="button"
                    className={`btn btn-sm ${avail ? 'btn-primary' : 'btn-outline'}`}
                    style={{ flex: 1, fontSize: 12 }}
                    onClick={() => handleQuickStatus(m, 'Running')}
                  >
                    Available
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${!avail ? 'btn-danger-solid' : 'btn-outline'}`}
                    style={{ flex: 1, fontSize: 12 }}
                    onClick={() => handleQuickStatus(m, 'Stopped')}
                  >
                    Not Available
                  </button>
                </div>

                <div style={{ display: 'flex', gap: 8, borderTop: '1px solid #f1f5f9', paddingTop: 10 }}>
                  <button type="button" className="btn btn-secondary btn-sm" style={{ flex: 1 }} onClick={() => openEdit(m)}>
                    <Edit2 size={14} /> Edit
                  </button>
                  <button type="button" className="btn btn-danger btn-sm" onClick={() => setDeleteTarget(m)}>
                    <Trash2 size={14} />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {modalOpen && (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ margin: '0 0 16px', fontSize: 20, fontWeight: 800 }}>
              {editing ? 'Edit Machine Details' : 'Add New Machine'}
            </h3>
            <form onSubmit={handleSave}>
              <div className="form-group">
                <label className="form-label">Machine Name</label>
                <input className="form-input" value={name} onChange={(e) => setName(e.target.value)} required />
              </div>
              <div className="form-group">
                <label className="form-label">Machine Status</label>
                <select className="form-select" value={status} onChange={(e) => setStatus(e.target.value)}>
                  <option value="Running">Available</option>
                  <option value="Stopped">Not Available</option>
                </select>
              </div>
              {!editing && (
                <>
                  <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr 1fr', gap: 8 }}>
                    <div className="form-group">
                      <label className="form-label">Min Cap</label>
                      <input className="form-input" value={minCap} onChange={(e) => setMinCap(e.target.value)} />
                    </div>
                    <div className="form-group">
                      <label className="form-label">Max Cap</label>
                      <input className="form-input" value={maxCap} onChange={(e) => setMaxCap(e.target.value)} />
                    </div>
                    <div className="form-group">
                      <label className="form-label">Unit</label>
                      <input className="form-input" value={unit} onChange={(e) => setUnit(e.target.value)} />
                    </div>
                  </div>
                  <div className="form-group">
                    <label className="form-label">Description</label>
                    <textarea className="form-textarea" rows={2} value={description} onChange={(e) => setDescription(e.target.value)} />
                  </div>
                </>
              )}
              <div className="form-group">
                <label className="form-label">Machine Image</label>
                <input type="file" accept="image/*" className="form-input" onChange={(e) => setImageFile(e.target.files?.[0] || null)} />
              </div>

              {editing && machineProducts.length > 0 && (
                <div style={{ marginBottom: 16 }}>
                  <div className="form-label">Machine Products</div>
                  <div style={{ display: 'flex', flexDirection: 'column', gap: 6 }}>
                    {machineProducts.map((p) => (
                      <div key={p.id} style={{ display: 'flex', alignItems: 'center', gap: 10, padding: 8, borderRadius: 10, background: '#F8F9FA' }}>
                        <img src={resolveMediaUrl(p.image, getProductFallbackImage(p.name))} alt={p.name} style={{ width: 34, height: 34, borderRadius: 8, objectFit: 'cover' }} />
                        <div style={{ flex: 1, fontSize: 13, fontWeight: 600 }}>{p.name}</div>
                        <div style={{ fontSize: 13, color: '#4F7E1C', fontWeight: 700 }}>₹{p.price} / {p.unit}</div>
                      </div>
                    ))}
                  </div>
                </div>
              )}

              <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Delete Machine"
        message={`Delete ${deleteTarget?.machine_name || deleteTarget?.name || 'this machine'}?`}
        confirmText="Delete"
        danger
        loading={saving}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </AdminLayout>
  );
}
