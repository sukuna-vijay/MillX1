import React, { useEffect, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { CreditCard, Banknote, QrCode, Upload, CheckCircle2, Copy, ArrowLeft } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import apiClient, { resolveMediaUrl } from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function UserPaymentPage() {
  const location = useLocation();
  const navigate = useNavigate();
  const { triggerSync } = useSync();
  const state = location.state;

  const [settings, setSettings] = useState(null);
  const [paymentMode, setPaymentMode] = useState('cash'); // 'cash' | 'upi'
  const [upiTxnRef, setUpiTxnRef] = useState('');
  const [screenshot, setScreenshot] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState('');
  const [confirmedOrder, setConfirmedOrder] = useState(null);

  useEffect(() => {
    apiClient
      .get('admin/payment_settings_get.php')
      .then((res) => {
        if (res.data?.status === 'success') {
          const s = res.data.settings;
          setSettings(s);
          if (s.cash_enabled !== 1 && s.upi_enabled === 1 && s.upi_configured) {
            setPaymentMode('upi');
          }
        }
      })
      .catch(() => {});
  }, []);

  if (!state?.product && !confirmedOrder) {
    return (
      <UserLayout title="Payment">
        <div className="card">
          <p>No active order selected.</p>
          <button type="button" className="btn btn-primary" onClick={() => navigate('/user/products')}>
            Browse Products
          </button>
        </div>
      </UserLayout>
    );
  }

  if (confirmedOrder) {
    return (
      <UserLayout>
        <div className="card" style={{ maxWidth: 520, margin: '24px auto', textAlign: 'center', padding: 32 }}>
          <div
            style={{
              width: 72,
              height: 72,
              borderRadius: '50%',
              background: '#EDF5E9',
              color: '#4F7E1C',
              display: 'inline-flex',
              alignItems: 'center',
              justifyContent: 'center',
              marginBottom: 16,
            }}
          >
            <CheckCircle2 size={40} />
          </div>
          <h2 style={{ margin: '0 0 8px', fontSize: 26, fontWeight: 800 }}>Order Confirmed!</h2>
          <p style={{ color: '#718096', marginBottom: 20 }}>
            Reference: <strong>{confirmedOrder.order_ref}</strong>
          </p>
          <div style={{ background: '#F8F9FA', borderRadius: 16, padding: 16, textAlign: 'left', marginBottom: 22, fontSize: 14 }}>
            <div><strong>Product:</strong> {confirmedOrder.product_name}</div>
            <div><strong>Quantity:</strong> {confirmedOrder.quantity} {confirmedOrder.unit}</div>
            <div><strong>Total:</strong> ₹{confirmedOrder.total_amount}</div>
            <div><strong>Payment:</strong> {confirmedOrder.payment_method} ({confirmedOrder.payment_status})</div>
            <div><strong>Status:</strong> {confirmedOrder.order_status}</div>
          </div>
          <div style={{ display: 'flex', gap: 10 }}>
            <button type="button" className="btn btn-outline" style={{ flex: 1 }} onClick={() => navigate('/user/home')}>
              Home
            </button>
            <button type="button" className="btn btn-primary" style={{ flex: 1 }} onClick={() => navigate('/user/orders')}>
              View My Orders
            </button>
          </div>
        </div>
      </UserLayout>
    );
  }

  const { product, quantity, collectionMethod, address } = state;
  const totalAmount = (Number(product.price) * quantity).toFixed(2);
  const cashLabel = collectionMethod === 'Home Delivery' ? 'Cash on Delivery' : 'Cash on Pickup';

  const handlePlaceOrder = async (e) => {
    e.preventDefault();
    setError('');
    setSubmitting(true);

    try {
      let res;
      if (paymentMode === 'upi') {
        if (upiTxnRef.trim().length < 6) {
          setError('Please enter a valid UPI Transaction ID / UTR (at least 6 characters).');
          setSubmitting(false);
          return;
        }
        if (!screenshot) {
          setError('Please upload your UPI payment screenshot.');
          setSubmitting(false);
          return;
        }
        const formData = new FormData();
        formData.append('product_id', String(product.id));
        formData.append('quantity', String(quantity));
        formData.append('address', address || '');
        formData.append('collection_method', collectionMethod);
        formData.append('payment_method', 'Google Pay / UPI');
        formData.append('upi_txn_ref', upiTxnRef.trim());
        formData.append('payment_screenshot', screenshot);
        res = await apiClient.post('user/order_create.php', formData);
      } else {
        res = await apiClient.post('user/order_create.php', {
          product_id: Number(product.id),
          quantity: Number(quantity),
          address: address || '',
          collection_method: collectionMethod,
          payment_method: cashLabel,
        });
      }

      if (res.data?.status === 'success' && res.data?.order) {
        triggerSync();
        setConfirmedOrder(res.data.order);
      } else {
        setError(res.data?.message || 'Order failed');
      }
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to place order');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <UserLayout>
      <div style={{ maxWidth: 640, margin: '0 auto' }}>
        <button type="button" className="btn btn-outline btn-sm" style={{ marginBottom: 14 }} onClick={() => navigate(-1)}>
          <ArrowLeft size={16} /> Back
        </button>

        <div className="card">
          <h2 style={{ margin: '0 0 16px', fontSize: 24, fontWeight: 800 }}>Complete Payment</h2>

          <div style={{ background: '#EDF5E9', padding: 16, borderRadius: 16, marginBottom: 20 }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', fontWeight: 700, fontSize: 16 }}>
              <span>{product.name} × {quantity} {product.unit || 'kg'}</span>
              <span style={{ color: '#4F7E1C' }}>₹{totalAmount}</span>
            </div>
            <div style={{ fontSize: 13, color: '#4F7E1C', marginTop: 4 }}>
              {collectionMethod} {address ? `• ${address}` : ''}
            </div>
          </div>

          {error && <div className="alert alert-error">{error}</div>}

          <form onSubmit={handlePlaceOrder}>
            <div className="form-group">
              <label className="form-label">Select Payment Method</label>
              <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                {(!settings || settings.cash_enabled === 1) && (
                  <button
                    type="button"
                    className={`btn ${paymentMode === 'cash' ? 'btn-primary' : 'btn-outline'}`}
                    onClick={() => setPaymentMode('cash')}
                  >
                    <Banknote size={18} /> {cashLabel}
                  </button>
                )}
                {settings?.upi_enabled === 1 && settings?.upi_configured && (
                  <button
                    type="button"
                    className={`btn ${paymentMode === 'upi' ? 'btn-primary' : 'btn-outline'}`}
                    onClick={() => setPaymentMode('upi')}
                  >
                    <QrCode size={18} /> Google Pay / UPI
                  </button>
                )}
              </div>
            </div>

            {paymentMode === 'upi' && settings && (
              <div style={{ background: '#F8F9FA', padding: 18, borderRadius: 16, marginBottom: 18 }}>
                <div style={{ textAlign: 'center', marginBottom: 14 }}>
                  <div style={{ fontWeight: 700, marginBottom: 6 }}>{settings.business_name}</div>
                  {settings.qr_image && (
                    <img
                      src={resolveMediaUrl(settings.qr_image)}
                      alt="Merchant UPI QR"
                      style={{ width: 200, height: 200, objectFit: 'contain', borderRadius: 12, background: '#fff', padding: 8 }}
                    />
                  )}
                  <div style={{ marginTop: 10, display: 'inline-flex', alignItems: 'center', gap: 8, background: '#fff', padding: '6px 12px', borderRadius: 999, border: '1px solid #e2e8f0' }}>
                    <span style={{ fontWeight: 600, fontSize: 13 }}>{settings.upi_id}</span>
                    <button
                      type="button"
                      style={{ border: 'none', background: 'none', color: '#4F7E1C', padding: 0 }}
                      onClick={() => navigator.clipboard?.writeText(settings.upi_id)}
                      title="Copy UPI ID"
                    >
                      <Copy size={14} />
                    </button>
                  </div>
                </div>

                <div className="form-group">
                  <label className="form-label">UPI Transaction ID / UTR</label>
                  <input
                    className="form-input"
                    placeholder="Enter 12-digit UTR / Transaction ID"
                    value={upiTxnRef}
                    onChange={(e) => setUpiTxnRef(e.target.value)}
                    required
                  />
                </div>

                <div className="form-group" style={{ marginBottom: 0 }}>
                  <label className="form-label">Upload Payment Screenshot</label>
                  <label className="btn btn-outline btn-block" style={{ cursor: 'pointer' }}>
                    <Upload size={16} />
                    <span>{screenshot ? screenshot.name : 'Choose Screenshot (JPG, PNG, WEBP)'}</span>
                    <input
                      type="file"
                      accept="image/jpeg,image/png,image/webp"
                      style={{ display: 'none' }}
                      onChange={(e) => setScreenshot(e.target.files?.[0] || null)}
                    />
                  </label>
                </div>
              </div>
            )}

            <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
              <CreditCard size={18} />
              <span>{submitting ? 'Placing Order...' : `Confirm Order (₹${totalAmount})`}</span>
            </button>
          </form>
        </div>
      </div>
    </UserLayout>
  );
}
