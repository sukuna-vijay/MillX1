import React, { useEffect, useState } from 'react';
import { Plus, Edit2, Trash2 } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient, { resolveMediaUrl, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function AdminPricesPage() {
  const { syncTick, triggerSync } = useSync();
  const [prices, setPrices] = useState([]);
  const [machines, setMachines] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const [name, setName] = useState('');
  const [price, setPrice] = useState('');
  const [unit, setUnit] = useState('kg');
  const [description, setDescription] = useState('');
  const [machineId, setMachineId] = useState('0');
  const [imageFile, setImageFile] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    Promise.all([
      apiClient.get('admin/price_list.php'),
      apiClient.get('admin/machines_list.php'),
    ])
      .then(([pRes, mRes]) => {
        if (Array.isArray(pRes.data)) setPrices(pRes.data);
        if (Array.isArray(mRes.data)) setMachines(mRes.data);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  const openAdd = () => {
    setEditing(null);
    setName('');
    setPrice('');
    setUnit('kg');
    setDescription('');
    setMachineId('0');
    setImageFile(null);
    setModalOpen(true);
  };

  const openEdit = (p) => {
    setEditing(p);
    setName(p.name || '');
    setPrice(String(p.price ?? ''));
    setUnit(p.unit || 'kg');
    setDescription(p.description || '');
    setMachineId(String(p.machine_id || '0'));
    setImageFile(null);
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const fd = new FormData();
      if (editing) fd.append('id', String(editing.id));
      fd.append('name', name.trim());
      fd.append('price', String(price));
      fd.append('unit', unit.trim());
      fd.append('description', description);
      if (!editing) fd.append('machine_id', machineId);
      if (imageFile) fd.append('image', imageFile);

      await apiClient.post(editing ? 'admin/price_update.php' : 'admin/price_add.php', fd);
      setModalOpen(false);
      triggerSync();
    } finally {
      setSaving(false);
    }
  };

  const handleDelete = async () => {
    if (!deleteTarget) return;
    setSaving(true);
    try {
      await apiClient.post('admin/price_delete.php', { id: Number(deleteTarget.id) });
      triggerSync();
    } finally {
      setSaving(false);
      setDeleteTarget(null);
    }
  };

  return (
    <AdminLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Price & Product Management</h1>
          <p className="page-subtitle">Manage milling rates and product catalog.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openAdd}>
          <Plus size={18} /> Add Product / Rate
        </button>
      </div>

      {loading ? (
        <div className="card">Loading prices...</div>
      ) : (
        <div className="grid-3">
          {prices.map((p) => (
            <div key={p.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <img
                  src={resolveMediaUrl(p.image, getProductFallbackImage(p.name))}
                  alt={p.name}
                  style={{ width: 60, height: 60, borderRadius: 14, objectFit: 'cover' }}
                />
                <div style={{ flex: 1 }}>
                  <div style={{ fontWeight: 700, fontSize: 16 }}>{p.name}</div>
                  <div style={{ color: '#4F7E1C', fontWeight: 800, fontSize: 17 }}>
                    ₹{p.price} <span style={{ fontSize: 12, color: '#718096', fontWeight: 500 }}>/ {p.unit || 'kg'}</span>
                  </div>
                </div>
              </div>
              {p.description && <div style={{ fontSize: 13, color: '#718096' }}>{p.description}</div>}
              <div style={{ display: 'flex', gap: 8, marginTop: 'auto' }}>
                <button type="button" className="btn btn-secondary btn-sm" style={{ flex: 1 }} onClick={() => openEdit(p)}>
                  <Edit2 size={14} /> Edit
                </button>
                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDeleteTarget(p)}>
                  <Trash2 size={14} />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {modalOpen && (
        <div className="modal-backdrop" onClick={() => setModalOpen(false)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ margin: '0 0 16px', fontSize: 20, fontWeight: 800 }}>
              {editing ? 'Edit Product' : 'Add New Product'}
            </h3>
            <form onSubmit={handleSave}>
              <div className="form-group">
                <label className="form-label">Product Name</label>
                <input className="form-input" value={name} onChange={(e) => setName(e.target.value)} required />
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div className="form-group">
                  <label className="form-label">Price (₹)</label>
                  <input type="number" step="0.01" className="form-input" value={price} onChange={(e) => setPrice(e.target.value)} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Unit</label>
                  <input className="form-input" value={unit} onChange={(e) => setUnit(e.target.value)} required />
                </div>
              </div>
              {!editing && (
                <div className="form-group">
                  <label className="form-label">Assigned Machine (optional)</label>
                  <select className="form-select" value={machineId} onChange={(e) => setMachineId(e.target.value)}>
                    <option value="0">General / All</option>
                    {machines.map((m) => (
                      <option key={m.id} value={m.id}>{m.machine_name || m.name}</option>
                    ))}
                  </select>
                </div>
              )}
              <div className="form-group">
                <label className="form-label">Description</label>
                <textarea className="form-textarea" rows={2} value={description} onChange={(e) => setDescription(e.target.value)} />
              </div>
              <div className="form-group">
                <label className="form-label">Product Image (optional)</label>
                <input type="file" accept="image/*" className="form-input" onChange={(e) => setImageFile(e.target.files?.[0] || null)} />
              </div>
              <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Product'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Delete Product"
        message={`Delete ${deleteTarget?.name}?`}
        confirmText="Delete"
        danger
        loading={saving}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </AdminLayout>
  );
}
