import React, { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Plus, Minus, Store, Truck, MessageSquare } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import apiClient, { resolveMediaUrl, getProductFallbackImage } from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useSync } from '../../context/SyncContext';

export default function UserProductDetailsPage() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { user } = useAuth();
  const { syncTick } = useSync();

  const [product, setProduct] = useState(location.state?.product || null);
  const [loading, setLoading] = useState(!location.state?.product);
  const [quantity, setQuantity] = useState(1);
  const [isHomeDelivery, setIsHomeDelivery] = useState(false);
  const [address, setAddress] = useState(user?.address || '');

  useEffect(() => {
    apiClient
      .get('user/prices.php')
      .then((res) => {
        if (Array.isArray(res.data)) {
          const found = res.data.find((p) => String(p.id) === String(id));
          if (found) setProduct(found);
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [id, syncTick]);

  // Match Android ProductDetailsActivity.java quantity threshold rule:
  // <= 4: Only Self-Pickup available, Home Delivery & address hidden
  // >= 5: Both visible, defaults to Home Delivery
  useEffect(() => {
    if (quantity <= 4) {
      setIsHomeDelivery(false);
    } else {
      setIsHomeDelivery(true);
    }
  }, [quantity]);

  if (loading) {
    return (
      <UserLayout>
        <div className="card">Loading product details...</div>
      </UserLayout>
    );
  }

  if (!product) {
    return (
      <UserLayout>
        <div className="card">
          <p>Product not found.</p>
          <button type="button" className="btn btn-primary" onClick={() => navigate('/user/products')}>
            Back to Products
          </button>
        </div>
      </UserLayout>
    );
  }

  const totalAmount = (Number(product.price) * quantity).toFixed(2);
  const showHomeDeliveryOption = quantity >= 5;

  const handleConfirm = (e) => {
    e.preventDefault();
    if (showHomeDeliveryOption && isHomeDelivery && !address.trim()) {
      alert('Please enter your delivery address.');
      return;
    }
    navigate('/user/payment', {
      state: {
        product,
        quantity,
        collectionMethod: isHomeDelivery ? 'Home Delivery' : 'Self Pick Up',
        address: showHomeDeliveryOption && isHomeDelivery ? address.trim() : '',
      },
    });
  };

  return (
    <UserLayout>
      <div style={{ maxWidth: 640, margin: '0 auto' }}>
        <button type="button" className="btn btn-outline btn-sm" style={{ marginBottom: 14 }} onClick={() => navigate(-1)}>
          <ArrowLeft size={16} /> Back
        </button>

        <div className="card">
          <div style={{ display: 'flex', gap: 16, alignItems: 'center', marginBottom: 20 }}>
            <img
              src={resolveMediaUrl(product.image, getProductFallbackImage(product.name))}
              alt={product.name}
              style={{ width: 92, height: 92, borderRadius: 18, objectFit: 'cover', background: '#f8f9fa' }}
              onError={(e) => {
                e.currentTarget.src = getProductFallbackImage(product.name);
              }}
            />
            <div>
              <h1 style={{ margin: '0 0 6px', fontSize: 24, fontWeight: 800 }}>{product.name}</h1>
              <div style={{ fontSize: 20, fontWeight: 800, color: '#4F7E1C' }}>
                ₹ {product.price} <span style={{ fontSize: 14, color: '#718096', fontWeight: 500 }}>/ {product.unit || 'kg'}</span>
              </div>
            </div>
          </div>

          <form onSubmit={handleConfirm}>
            <div className="form-group">
              <label className="form-label">Quantity ({product.unit || 'kg'})</label>
              <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
                <button
                  type="button"
                  className="btn btn-outline btn-sm"
                  onClick={() => setQuantity((q) => Math.max(1, q - 1))}
                >
                  <Minus size={16} />
                </button>
                <input
                  type="number"
                  min={1}
                  className="form-input"
                  style={{ textAlign: 'center', width: 90, fontWeight: 700 }}
                  value={quantity}
                  onChange={(e) => setQuantity(Math.max(1, Number(e.target.value) || 1))}
                />
                <button
                  type="button"
                  className="btn btn-outline btn-sm"
                  onClick={() => setQuantity((q) => q + 1)}
                >
                  <Plus size={16} />
                </button>
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Collection Method</label>
              <div style={{ display: 'grid', gridTemplateColumns: showHomeDeliveryOption ? '1fr 1fr' : '1fr', gap: 10 }}>
                <button
                  type="button"
                  className={`btn ${!isHomeDelivery ? 'btn-primary' : 'btn-outline'}`}
                  onClick={() => setIsHomeDelivery(false)}
                >
                  <Store size={16} /> Self Pick Up
                </button>
                {showHomeDeliveryOption && (
                  <button
                    type="button"
                    className={`btn ${isHomeDelivery ? 'btn-primary' : 'btn-outline'}`}
                    onClick={() => setIsHomeDelivery(true)}
                  >
                    <Truck size={16} /> Home Delivery
                  </button>
                )}
              </div>
              {!showHomeDeliveryOption && (
                <div style={{ fontSize: 12, color: '#718096', marginTop: 6 }}>
                  Home Delivery is available for orders of 5 {product.unit || 'kg'} or more.
                </div>
              )}
            </div>

            {showHomeDeliveryOption && isHomeDelivery && (
              <div className="form-group">
                <label className="form-label">Delivery Address</label>
                <textarea
                  className="form-textarea"
                  rows={3}
                  placeholder="Enter delivery address"
                  value={address}
                  onChange={(e) => setAddress(e.target.value)}
                  required
                />
              </div>
            )}

            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                padding: 16,
                borderRadius: 14,
                background: '#EDF5E9',
                marginBottom: 18,
              }}
            >
              <span style={{ fontWeight: 700, color: '#2D3E33' }}>Total</span>
              <span style={{ fontSize: 22, fontWeight: 800, color: '#4F7E1C' }}>₹ {totalAmount}</span>
            </div>

            <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <button type="submit" className="btn btn-primary btn-block">
                Confirm Order
              </button>
              <button
                type="button"
                className="btn btn-secondary btn-block"
                onClick={() =>
                  navigate(
                    `/user/feedback?type=product&productId=${product.id}&productName=${encodeURIComponent(product.name)}`
                  )
                }
              >
                <MessageSquare size={16} /> Write Review
              </button>
            </div>
          </form>
        </div>
      </div>
    </UserLayout>
  );
}
