import React, { useEffect, useState } from 'react';
import { Star, Trash2 } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import apiClient from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function AdminFeedbackPage() {
  const { syncTick, triggerSync } = useSync();
  const [filter, setFilter] = useState('');
  const [feedbacks, setFeedbacks] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const url = filter ? `admin/feedback_list.php?type=${filter}` : 'admin/feedback_list.php';
    apiClient
      .get(url)
      .then((res) => {
        if (res.data?.status === 'success') setFeedbacks(res.data.feedback || []);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [filter, syncTick]);

  const handleDelete = async (id) => {
    await apiClient.post('admin/feedback_delete.php', { id });
    triggerSync();
  };

  return (
    <AdminLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Customer Feedback</h1>
          <p className="page-subtitle">Reviews across machines, products, and the app.</p>
        </div>
        <div style={{ display: 'flex', gap: 6 }}>
          {[
            { id: '', label: 'All' },
            { id: 'app', label: 'App' },
            { id: 'machine', label: 'Machine' },
            { id: 'product', label: 'Product' },
          ].map((t) => (
            <button
              key={t.id}
              type="button"
              className={`btn btn-sm ${filter === t.id ? 'btn-primary' : 'btn-outline'}`}
              onClick={() => setFilter(t.id)}
            >
              {t.label}
            </button>
          ))}
        </div>
      </div>

      {loading ? (
        <div className="card">Loading feedback...</div>
      ) : feedbacks.length === 0 ? (
        <div className="card">No feedback entries found.</div>
      ) : (
        <div className="grid-2">
          {feedbacks.map((f) => (
            <div key={f.id} className="card" style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'flex-start' }}>
                <div>
                  <div style={{ fontWeight: 700, fontSize: 16 }}>{f.user_name}</div>
                  <div style={{ fontSize: 12, color: '#718096' }}>{f.user_email} • {f.category}</div>
                </div>
                <button type="button" className="btn btn-danger btn-sm" onClick={() => handleDelete(f.id)}>
                  <Trash2 size={14} />
                </button>
              </div>
              <div style={{ display: 'flex', gap: 4 }}>
                {[1, 2, 3, 4, 5].map((s) => (
                  <Star key={s} size={16} fill={s <= f.rating ? '#F59E0B' : 'none'} color={s <= f.rating ? '#F59E0B' : '#CBD5E1'} />
                ))}
              </div>
              <div style={{ fontSize: 14, color: '#2D3748' }}>{f.message}</div>
              {(f.machine_name || f.product_name) && (
                <div style={{ fontSize: 12, color: '#4F7E1C', fontWeight: 600 }}>
                  Target: {f.machine_name || f.product_name}
                </div>
              )}
              <div style={{ fontSize: 11, color: '#A0AEC0' }}>{f.created_at}</div>
            </div>
          ))}
        </div>
      )}
    </AdminLayout>
  );
}
