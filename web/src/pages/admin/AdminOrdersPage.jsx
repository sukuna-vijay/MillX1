import React, { useEffect, useState } from 'react';
import { CheckCircle2, XCircle, Trash2, Eye } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient, { resolveMediaUrl, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

const ORDER_STEPS = ['confirmed', 'milling', 'quality', 'ready'];

export default function AdminOrdersPage() {
  const { syncTick, triggerSync } = useSync();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [proofModal, setProofModal] = useState(null);
  const [rejectReason, setRejectReason] = useState('');
  const [clearModal, setClearModal] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    apiClient
      .get('admin/orders_list.php')
      .then((res) => {
        if (res.data?.status === 'success') setOrders(res.data.orders || []);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  const updateOrderStatus = async (orderId, status) => {
    await apiClient.post('admin/order_update.php', { order_id: Number(orderId), status });
    triggerSync();
  };

  const verifyPayment = async (orderId, action) => {
    if (action === 'reject' && !rejectReason.trim()) {
      alert('Please enter a rejection reason');
      return;
    }
    setBusy(true);
    try {
      await apiClient.post('admin/order_payment_verify.php', {
        order_id: Number(orderId),
        action,
        rejection_reason: rejectReason.trim(),
      });
      setProofModal(null);
      setRejectReason('');
      triggerSync();
    } finally {
      setBusy(false);
    }
  };

  const clearHistory = async () => {
    setBusy(true);
    try {
      await apiClient.post('admin/orders_clear_history.php', {});
      triggerSync();
    } finally {
      setBusy(false);
      setClearModal(false);
    }
  };

  return (
    <AdminLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Customer Orders</h1>
          <p className="page-subtitle">Manage milling stages and verify UPI payments.</p>
        </div>
        {orders.length > 0 && (
          <button type="button" className="btn btn-danger btn-sm" onClick={() => setClearModal(true)}>
            <Trash2 size={15} /> Clear History
          </button>
        )}
      </div>

      {loading ? (
        <div className="card">Loading orders...</div>
      ) : orders.length === 0 ? (
        <div className="card">No customer orders found.</div>
      ) : (
        <div className="grid-2">
          {orders.map((o) => {
            const st = (o.order_status || 'Booked').toLowerCase();
            const isUpi = (o.payment_method || '').toLowerCase().includes('upi');
            return (
              <div key={o.order_id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
                <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
                  <img
                    src={resolveMediaUrl(o.image, getProductFallbackImage(o.product_name))}
                    alt={o.product_name}
                    style={{ width: 56, height: 56, borderRadius: 14, objectFit: 'cover' }}
                  />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: 16 }}>
                      {o.product_name} <span style={{ color: '#4F7E1C' }}>× {o.quantity}</span>
                    </div>
                    <div style={{ fontSize: 13, color: '#718096' }}>
                      {o.user_name} ({o.user_phone}) • {o.order_ref || `#${o.order_id}`}
                    </div>
                  </div>
                  <span
                    className={`status-pill ${
                      st === 'cancelled' || st === 'rejected'
                        ? 'status-repair'
                        : ['booked', 'confirmed', 'completed', 'ready'].includes(st)
                        ? 'status-available'
                        : 'status-warning'
                    }`}
                  >
                    {o.order_status}
                  </span>
                </div>

                <div style={{ background: '#F8F9FA', padding: 12, borderRadius: 12, fontSize: 13 }}>
                  <div><strong>Total:</strong> ₹{o.total_amount} • <strong>Collection:</strong> {o.collection_method}</div>
                  {o.address && <div><strong>Address:</strong> {o.address}</div>}
                  <div><strong>Payment:</strong> {o.payment_method} ({o.payment_status})</div>
                  {o.upi_txn_ref && <div><strong>UTR:</strong> {o.upi_txn_ref}</div>}
                </div>

                {st !== 'cancelled' && (
                  <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                    {ORDER_STEPS.map((step) => (
                      <button
                        key={step}
                        type="button"
                        className={`btn btn-sm ${st === step ? 'btn-primary' : 'btn-outline'}`}
                        style={{ flex: 1, textTransform: 'capitalize', padding: '6px 8px', fontSize: 12 }}
                        onClick={() => updateOrderStatus(o.order_id, step)}
                      >
                        {step}
                      </button>
                    ))}
                  </div>
                )}

                {isUpi && o.payment_proof_image && (
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => setProofModal(o)}>
                    <Eye size={15} /> View UPI Proof & Verify
                  </button>
                )}
              </div>
            );
          })}
        </div>
      )}

      {proofModal && (
        <div className="modal-backdrop" onClick={() => setProofModal(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ margin: '0 0 12px', fontSize: 20, fontWeight: 800 }}>UPI Payment Verification</h3>
            <p style={{ fontSize: 14, color: '#718096', margin: '0 0 12px' }}>
              Order {proofModal.order_ref} • UTR: <strong>{proofModal.upi_txn_ref}</strong> • ₹{proofModal.total_amount}
            </p>
            <img
              src={resolveMediaUrl(proofModal.payment_proof_image)}
              alt="Payment proof"
              style={{ width: '100%', maxHeight: 320, objectFit: 'contain', borderRadius: 14, background: '#f1f5f9', marginBottom: 14 }}
            />
            <div className="form-group">
              <label className="form-label">Rejection Reason (required only if rejecting)</label>
              <input
                className="form-input"
                placeholder="e.g. UTR mismatch or blurry screenshot"
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
              />
            </div>
            <div style={{ display: 'flex', gap: 10 }}>
              <button type="button" className="btn btn-danger" style={{ flex: 1 }} disabled={busy} onClick={() => verifyPayment(proofModal.order_id, 'reject')}>
                <XCircle size={16} /> Reject
              </button>
              <button type="button" className="btn btn-primary" style={{ flex: 1 }} disabled={busy} onClick={() => verifyPayment(proofModal.order_id, 'verify')}>
                <CheckCircle2 size={16} /> Verify
              </button>
            </div>
          </div>
        </div>
      )}

      <ConfirmModal
        open={clearModal}
        title="Clear Admin Order History"
        message="This hides completed and cancelled orders from the admin list."
        confirmText="Clear History"
        danger
        loading={busy}
        onConfirm={clearHistory}
        onCancel={() => setClearModal(false)}
      />
    </AdminLayout>
  );
}
