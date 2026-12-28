import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Search, ArrowRight } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import apiClient, { resolveMediaUrl, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function UserProductsPage() {
  const { syncTick } = useSync();
  const navigate = useNavigate();
  const [products, setProducts] = useState([]);
  const [search, setSearch] = useState('');
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiClient
      .get('user/prices.php')
      .then((res) => {
        if (Array.isArray(res.data)) setProducts(res.data);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  const filtered = products.filter((p) =>
    (p.name || '').toLowerCase().includes(search.toLowerCase())
  );

  return (
    <UserLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Products</h1>
          <p className="page-subtitle">Select a product to view details and place an order.</p>
        </div>
        <div className="input-with-icon" style={{ minWidth: 250 }}>
          <Search size={18} className="input-icon" />
          <input
            className="form-input"
            placeholder="Search products..."
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
        </div>
      </div>

      {loading ? (
        <div className="card">Loading products...</div>
      ) : filtered.length === 0 ? (
        <div className="card">No products found.</div>
      ) : (
        <div className="grid-2">
          {filtered.map((p) => (
            <div
              key={p.id}
              className="card card-interactive"
              onClick={() => navigate(`/user/products/${p.id}`, { state: { product: p } })}
              style={{ display: 'flex', flexDirection: 'column', gap: 12 }}
            >
              <img
                src={resolveMediaUrl(p.image, getProductFallbackImage(p.name))}
                alt={p.name}
                style={{ width: '100%', height: 170, objectFit: 'cover', borderRadius: 16, background: '#f8f9fa' }}
                onError={(e) => {
                  e.currentTarget.src = getProductFallbackImage(p.name);
                }}
              />
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 700, fontSize: 18 }}>{p.name}</div>
                {p.description && (
                  <div style={{ fontSize: 13, color: '#718096', marginTop: 4 }}>{p.description}</div>
                )}
              </div>
              <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', paddingTop: 6 }}>
                <div>
                  <span style={{ fontSize: 20, fontWeight: 800, color: '#4F7E1C' }}>₹ {p.price}</span>
                  <span style={{ fontSize: 13, color: '#718096' }}> / {p.unit || 'kg'}</span>
                </div>
                <span className="btn btn-primary btn-sm">
                  Details <ArrowRight size={14} />
                </span>
              </div>
            </div>
          ))}
        </div>
      )}
    </UserLayout>
  );
}
