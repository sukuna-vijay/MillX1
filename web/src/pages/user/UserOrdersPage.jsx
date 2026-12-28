import React, { useEffect, useState } from 'react';
import { RefreshCw, Trash2, Upload, XCircle } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient, { resolveMediaUrl, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

function getOrderStatusStyle(rawStatus = '') {
  const s = rawStatus.trim().toLowerCase();
  if (s === 'booked' || s === 'confirmed' || s === '') {
    return { cls: 'status-available', label: 'Booked', canCancel: true };
  }
  if (s === 'processing' || s === 'milling') {
    return { cls: 'status-info', label: rawStatus, canCancel: true };
  }
  if (s === 'quality' || s === 'ready' || s === 'completed') {
    return { cls: 'status-available', label: rawStatus, canCancel: false };
  }
  if (s === 'cancelled' || s === 'rejected') {
    return { cls: 'status-repair', label: 'Cancelled', canCancel: false };
  }
  return { cls: 'status-unavailable', label: rawStatus, canCancel: s === 'pending' };
}

function getPaymentStatusStyle(payStatus = '') {
  const p = payStatus.trim().toLowerCase();
  if (p === 'verified') return 'status-available';
  if (p === 'rejected') return 'status-repair';
  return 'status-warning';
}

export default function UserOrdersPage() {
  const { syncTick, triggerSync } = useSync();
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [selectedOrder, setSelectedOrder] = useState(null);
  const [cancelTarget, setCancelTarget] = useState(null);
  const [clearModal, setClearModal] = useState(false);
  const [resubmitTarget, setResubmitTarget] = useState(null);
  const [utr, setUtr] = useState('');
  const [proofFile, setProofFile] = useState(null);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState('');

  const loadOrders = async () => {
    try {
      const res = await apiClient.get('user/order_status.php');
      if (res.data?.status === 'success') {
        setOrders(Array.isArray(res.data.orders) ? res.data.orders : []);
        setError('');
      } else {
        setError(res.data?.message || 'Failed to load orders.');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to connect to server to fetch orders.');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadOrders();
  }, [syncTick]);

  const handleCancelOrder = async () => {
    if (!cancelTarget) return;
    setBusy(true);
    try {
      const res = await apiClient.post('user/order_cancel.php', { order_id: Number(cancelTarget.order_id) });
      setMsg(res.data?.message || 'Order cancelled');
      triggerSync();
    } catch (err) {
      setError(err.response?.data?.message || 'Unable to cancel order');
    } finally {
      setBusy(false);
      setCancelTarget(null);
    }
  };

  const handleClearHistory = async () => {
    setBusy(true);
    try {
      await apiClient.post('user/order_history_clear.php');
      triggerSync();
    } catch {
      setError('Failed to clear order history');
    } finally {
      setBusy(false);
      setClearModal(false);
    }
  };

  const handleResubmit = async (e) => {
    e.preventDefault();
    if (!resubmitTarget || !proofFile || utr.trim().length < 6) return;
    setBusy(true);
    try {
      const fd = new FormData();
      fd.append('order_id', String(resubmitTarget.order_id));
      fd.append('upi_txn_ref', utr.trim());
      fd.append('payment_screenshot', proofFile);
      const res = await apiClient.post('user/order_resubmit_payment.php', fd);
      setMsg(res.data?.message || 'Payment resubmitted');
      triggerSync();
      setResubmitTarget(null);
      setUtr('');
      setProofFile(null);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to resubmit payment');
    } finally {
      setBusy(false);
    }
  };

  return (
    <UserLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">My Orders</h1>
          <p className="page-subtitle">Track milling progress, payment verification, and order history.</p>
        </div>
        <div style={{ display: 'flex', gap: 8 }}>
          <button type="button" className="btn btn-secondary btn-sm" onClick={triggerSync}>
            <RefreshCw size={15} /> Refresh
          </button>
          {orders.length > 0 && (
            <button type="button" className="btn btn-danger btn-sm" onClick={() => setClearModal(true)}>
              <Trash2 size={15} /> Clear History
            </button>
          )}
        </div>
      </div>

      {msg && <div className="alert alert-success">{msg}</div>}
      {error && (
        <div className="alert alert-error" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
          <span>{error}</span>
          <button type="button" className="btn btn-outline btn-sm" onClick={loadOrders}>
            Retry
          </button>
        </div>
      )}

      {loading ? (
        <div className="card">Loading your orders...</div>
      ) : error && orders.length === 0 ? null : orders.length === 0 ? (
        <div className="card">No orders found.</div>
      ) : (
        <div className="grid-2">
          {orders.map((o) => {
            const stInfo = getOrderStatusStyle(o.order_status);
            const payStatus = o.payment_status || 'Payment Due';
            const payCls = getPaymentStatusStyle(payStatus);
            const isCancelled = (o.order_status || '').toLowerCase() === 'cancelled';
            const isRejected = payStatus.toLowerCase() === 'rejected' && !isCancelled;
            const unitPrice = Number(o.unit_price || o.price || 0);
            const totalAmount = Number(o.total_amount || unitPrice * Number(o.quantity || 1));

            return (
              <div
                key={o.order_id}
                className="card card-interactive"
                onClick={() => setSelectedOrder(o)}
                style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
              >
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', fontSize: 12, color: '#718096' }}>
                  <strong style={{ color: '#1A202C' }}>Order #{o.order_ref || o.order_id}</strong>
                  <span>{o.created_at}</span>
                </div>

                <div style={{ display: 'flex', gap: 12, alignItems: 'center' }}>
                  <img
                    src={resolveMediaUrl(o.image, getProductFallbackImage(o.product_name))}
                    alt={o.product_name}
                    style={{ width: 60, height: 60, borderRadius: 14, objectFit: 'cover', background: '#f8f9fa' }}
                    onError={(e) => {
                      e.currentTarget.src = getProductFallbackImage(o.product_name);
                    }}
                  />
                  <div style={{ flex: 1 }}>
                    <div style={{ fontWeight: 700, fontSize: 16 }}>{o.product_name || 'Product'}</div>
                    <div style={{ fontSize: 13, color: '#718096', marginTop: 2 }}>
                      Qty: {o.quantity} (₹{unitPrice.toFixed(2)} / {o.unit || 'unit'})
                    </div>
                  </div>
                  <span className={`status-pill ${stInfo.cls}`}>{stInfo.label}</span>
                </div>

                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    alignItems: 'center',
                    background: '#F8F9FA',
                    padding: 12,
                    borderRadius: 12,
                    fontSize: 13,
                  }}
                >
                  <div>
                    <div style={{ color: '#718096', fontSize: 12 }}>{o.payment_method || 'Cash on Pickup'}</div>
                    <div style={{ fontWeight: 800, fontSize: 16, color: '#1A202C', marginTop: 2 }}>
                      ₹{totalAmount.toFixed(2)}
                    </div>
                  </div>
                  <span className={`status-pill ${payCls}`}>{payStatus}</span>
                </div>

                {!isCancelled && isRejected && o.payment_rejection_reason && (
                  <div className="alert alert-error" style={{ marginBottom: 0, padding: '8px 12px', fontSize: 13 }}>
                    <strong>Reason:</strong> {o.payment_rejection_reason}
                  </div>
                )}

                <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }} onClick={(e) => e.stopPropagation()}>
                  {isRejected && (
                    <button type="button" className="btn btn-primary btn-sm" onClick={() => setResubmitTarget(o)}>
                      <Upload size={14} /> Resubmit UPI Proof
                    </button>
                  )}
                  {stInfo.canCancel && (
                    <button type="button" className="btn btn-danger btn-sm" onClick={() => setCancelTarget(o)}>
                      <XCircle size={14} /> Cancel Order
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {selectedOrder && (
        <div className="modal-backdrop" onClick={() => setSelectedOrder(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ margin: '0 0 12px', fontSize: 20, fontWeight: 800 }}>
              Order #{selectedOrder.order_ref || selectedOrder.order_id}
            </h3>
            <div style={{ display: 'flex', gap: 12, alignItems: 'center', marginBottom: 14 }}>
              <img
                src={resolveMediaUrl(selectedOrder.image, getProductFallbackImage(selectedOrder.product_name))}
                alt={selectedOrder.product_name}
                style={{ width: 64, height: 64, borderRadius: 14, objectFit: 'cover' }}
              />
              <div>
                <div style={{ fontWeight: 700, fontSize: 17 }}>{selectedOrder.product_name}</div>
                <div style={{ fontSize: 13, color: '#718096' }}>{selectedOrder.created_at}</div>
              </div>
            </div>
            <div style={{ background: '#F8F9FA', padding: 14, borderRadius: 14, fontSize: 14, display: 'grid', gap: 6, marginBottom: 16 }}>
              <div><strong>Quantity:</strong> {selectedOrder.quantity} {selectedOrder.unit || 'unit'}</div>
              <div><strong>Unit Price:</strong> ₹{Number(selectedOrder.unit_price || selectedOrder.price || 0).toFixed(2)}</div>
              <div><strong>Total Amount:</strong> ₹{Number(selectedOrder.total_amount || 0).toFixed(2)}</div>
              <div><strong>Collection:</strong> {selectedOrder.collection_method || 'Self Pick Up'}</div>
              {selectedOrder.address && <div><strong>Address:</strong> {selectedOrder.address}</div>}
              <div><strong>Order Status:</strong> {selectedOrder.order_status}</div>
              <div><strong>Payment Method:</strong> {selectedOrder.payment_method}</div>
              <div><strong>Payment Status:</strong> {selectedOrder.payment_status}</div>
              {selectedOrder.upi_txn_ref && <div><strong>UPI UTR:</strong> {selectedOrder.upi_txn_ref}</div>}
            </div>
            <button type="button" className="btn btn-outline btn-block" onClick={() => setSelectedOrder(null)}>
              Close
            </button>
          </div>
        </div>
      )}

      <ConfirmModal
        open={Boolean(cancelTarget)}
        title="Cancel Order"
        message={`Are you sure you want to cancel order #${cancelTarget?.order_ref || cancelTarget?.order_id || ''}?`}
        confirmText="Yes, Cancel"
        danger
        loading={busy}
        onConfirm={handleCancelOrder}
        onCancel={() => setCancelTarget(null)}
      />

      <ConfirmModal
        open={clearModal}
        title="Clear History"
        message="Are you sure you want to clear your order history?"
        confirmText="Clear History"
        danger
        loading={busy}
        onConfirm={handleClearHistory}
        onCancel={() => setClearModal(false)}
      />

      {resubmitTarget && (
        <div className="modal-backdrop" onClick={() => setResubmitTarget(null)}>
          <div className="modal-card" onClick={(e) => e.stopPropagation()}>
            <h3 style={{ margin: '0 0 14px', fontSize: 20, fontWeight: 800 }}>Resubmit UPI Payment</h3>
            <form onSubmit={handleResubmit}>
              <div className="form-group">
                <label className="form-label">UPI Transaction ID / UTR</label>
                <input
                  className="form-input"
                  placeholder="Enter UTR number"
                  value={utr}
                  onChange={(e) => setUtr(e.target.value)}
                  required
                />
              </div>
              <div className="form-group">
                <label className="form-label">Payment Screenshot</label>
                <input
                  type="file"
                  accept="image/jpeg,image/png,image/webp"
                  className="form-input"
                  onChange={(e) => setProofFile(e.target.files?.[0] || null)}
                  required
                />
              </div>
              <div style={{ display: 'flex', gap: 10, justifyContent: 'flex-end' }}>
                <button type="button" className="btn btn-outline" onClick={() => setResubmitTarget(null)}>
                  Cancel
                </button>
                <button type="submit" className="btn btn-primary" disabled={busy}>
                  {busy ? 'Uploading...' : 'Submit Payment'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}
    </UserLayout>
  );
}
