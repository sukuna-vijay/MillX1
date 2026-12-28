import React, { useEffect, useState } from 'react';
import { Plus, Edit2, Trash2 } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient, { resolveMediaUrl, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function AdminStockPage() {
  const { syncTick, triggerSync } = useSync();
  const [stocks, setStocks] = useState([]);
  const [loading, setLoading] = useState(true);
  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState(null);
  const [deleteTarget, setDeleteTarget] = useState(null);

  const [name, setName] = useState('');
  const [quantity, setQuantity] = useState('');
  const [unit, setUnit] = useState('kg');
  const [imageFile, setImageFile] = useState(null);
  const [saving, setSaving] = useState(false);

  useEffect(() => {
    apiClient
      .get('admin/stock_list.php')
      .then((res) => {
        if (Array.isArray(res.data)) setStocks(res.data);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  const openAdd = () => {
    setEditing(null);
    setName('');
    setQuantity('');
    setUnit('kg');
    setImageFile(null);
    setModalOpen(true);
  };

  const openEdit = (s) => {
    setEditing(s);
    setName(s.product_name || '');
    setQuantity(String(s.product_quantity ?? ''));
    setUnit(s.unit || 'kg');
    setImageFile(null);
    setModalOpen(true);
  };

  const handleSave = async (e) => {
    e.preventDefault();
    setSaving(true);
    try {
      const fd = new FormData();
      if (editing) fd.append('product_id', String(editing.product_id));
      fd.append('product_name', name.trim());
      fd.append('product_quantity', String(quantity));
      fd.append('unit', unit.trim());
      if (imageFile) fd.append('image', imageFile);
      await apiClient.post(editing ? 'admin/stock_update.php' : 'admin/stock_add.php', fd);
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
      await apiClient.post('admin/stock_delete.php', { id: Number(deleteTarget.product_id) });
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
          <h1 className="page-title">Stock Management</h1>
          <p className="page-subtitle">Add or update available grain & product stock.</p>
        </div>
        <button type="button" className="btn btn-primary" onClick={openAdd}>
          <Plus size={18} /> Add Stock Item
        </button>
      </div>

      {loading ? (
        <div className="card">Loading stock...</div>
      ) : (
        <div className="grid-3">
          {stocks.map((s) => (
            <div key={s.product_id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <img
                  src={resolveMediaUrl(s.image, getProductFallbackImage(s.product_name))}
                  alt={s.product_name}
                  style={{ width: 60, height: 60, borderRadius: 14, objectFit: 'cover' }}
                />
                <div>
                  <div style={{ fontWeight: 700, fontSize: 16 }}>{s.product_name}</div>
                  <div style={{ color: '#4F7E1C', fontWeight: 800, fontSize: 15 }}>
                    {s.product_quantity} {s.unit || 'kg'}
                  </div>
                </div>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="button" className="btn btn-secondary btn-sm" style={{ flex: 1 }} onClick={() => openEdit(s)}>
                  <Edit2 size={14} /> Edit
                </button>
                <button type="button" className="btn btn-danger btn-sm" onClick={() => setDeleteTarget(s)}>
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
              {editing ? 'Edit Stock Item' : 'Add Stock Item'}
            </h3>
            <form onSubmit={handleSave}>
              <div className="form-group">
                <label className="form-label">Item Name</label>
                <input className="form-input" value={name} onChange={(e) => setName(e.target.value)} required />
              </div>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 10 }}>
                <div className="form-group">
                  <label className="form-label">Quantity</label>
                  <input type="number" className="form-input" value={quantity} onChange={(e) => setQuantity(e.target.value)} required />
                </div>
                <div className="form-group">
                  <label className="form-label">Unit</label>
                  <input className="form-input" value={unit} onChange={(e) => setUnit(e.target.value)} required />
                </div>
              </div>
              <div className="form-group">
                <label className="form-label">Image (optional)</label>
                <input type="file" accept="image/*" className="form-input" onChange={(e) => setImageFile(e.target.files?.[0] || null)} />
              </div>
              <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-outline" onClick={() => setModalOpen(false)}>Cancel</button>
                <button type="submit" className="btn btn-primary" disabled={saving}>{saving ? 'Saving...' : 'Save Stock'}</button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Delete Stock Item"
        message={`Delete ${deleteTarget?.product_name}?`}
        confirmText="Delete"
        danger
        loading={saving}
        onConfirm={handleDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </AdminLayout>
  );
}
