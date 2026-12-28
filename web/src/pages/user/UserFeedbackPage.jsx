import React, { useEffect, useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router-dom';
import { Star, Send, ArrowLeft } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import apiClient from '../../api/client';

export default function UserFeedbackPage() {
  const [searchParams] = useSearchParams();
  const navigate = useNavigate();

  const initialType = searchParams.get('type') || 'app';
  const initialMachineId = searchParams.get('machineId') || '';
  const initialProductId = searchParams.get('productId') || '';

  const [feedbackType, setFeedbackType] = useState(
    ['app', 'machine', 'product'].includes(initialType) ? initialType : 'app'
  );
  const [machines, setMachines] = useState([]);
  const [products, setProducts] = useState([]);
  const [machineId, setMachineId] = useState(initialMachineId);
  const [productId, setProductId] = useState(initialProductId);
  const [rating, setRating] = useState(5);
  const [message, setMessage] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [statusMsg, setStatusMsg] = useState({ type: '', text: '' });

  useEffect(() => {
    apiClient.get('user/machine_list.php').then((r) => Array.isArray(r.data) && setMachines(r.data)).catch(() => {});
    apiClient.get('user/prices.php').then((r) => Array.isArray(r.data) && setProducts(r.data)).catch(() => {});
  }, []);

  const handleSubmit = async (e) => {
    e.preventDefault();
    setStatusMsg({ type: '', text: '' });
    setSubmitting(true);
    try {
      const payload = {
        feedback_type: feedbackType,
        rating,
        message: message.trim(),
        ...(feedbackType === 'machine' ? { machine_id: Number(machineId) } : {}),
        ...(feedbackType === 'product' ? { product_id: Number(productId) } : {}),
      };
      const res = await apiClient.post('user/feedback_submit.php', payload);
      if (res.data?.status === 'success') {
        setStatusMsg({ type: 'success', text: res.data.message || 'Feedback submitted!' });
        setMessage('');
      } else {
        setStatusMsg({ type: 'error', text: res.data?.message || 'Submission failed' });
      }
    } catch (err) {
      setStatusMsg({ type: 'error', text: err.response?.data?.message || 'Error submitting feedback' });
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <UserLayout>
      <div style={{ maxWidth: 600, margin: '0 auto' }}>
        <button type="button" className="btn btn-outline btn-sm" style={{ marginBottom: 14 }} onClick={() => navigate(-1)}>
          <ArrowLeft size={16} /> Back
        </button>

        <div className="page-header">
          <div>
            <h1 className="page-title">Send Feedback</h1>
            <p className="page-subtitle">Share your experience about our machines, products, or app.</p>
          </div>
        </div>

        <div className="card">
          {statusMsg.text && (
            <div className={`alert ${statusMsg.type === 'success' ? 'alert-success' : 'alert-error'}`}>
              {statusMsg.text}
            </div>
          )}

          <form onSubmit={handleSubmit}>
            <div className="form-group">
              <label className="form-label">Feedback Category</label>
              <div style={{ display: 'grid', gridTemplateColumns: 'repeat(3, 1fr)', gap: 8 }}>
                {[
                  { id: 'app', label: 'App' },
                  { id: 'machine', label: 'Machine' },
                  { id: 'product', label: 'Product' },
                ].map((t) => (
                  <button
                    key={t.id}
                    type="button"
                    className={`btn btn-sm ${feedbackType === t.id ? 'btn-primary' : 'btn-outline'}`}
                    onClick={() => setFeedbackType(t.id)}
                  >
                    {t.label}
                  </button>
                ))}
              </div>
            </div>

            {feedbackType === 'machine' && (
              <div className="form-group">
                <label className="form-label">Select Machine</label>
                <select className="form-select" value={machineId} onChange={(e) => setMachineId(e.target.value)} required>
                  <option value="">-- Choose Machine --</option>
                  {machines.map((m) => (
                    <option key={m.id} value={m.id}>{m.machine_name || m.name}</option>
                  ))}
                </select>
              </div>
            )}

            {feedbackType === 'product' && (
              <div className="form-group">
                <label className="form-label">Select Product</label>
                <select className="form-select" value={productId} onChange={(e) => setProductId(e.target.value)} required>
                  <option value="">-- Choose Product --</option>
                  {products.map((p) => (
                    <option key={p.id} value={p.id}>{p.name}</option>
                  ))}
                </select>
              </div>
            )}

            <div className="form-group">
              <label className="form-label">Rating</label>
              <div style={{ display: 'flex', gap: 8 }}>
                {[1, 2, 3, 4, 5].map((star) => (
                  <button
                    key={star}
                    type="button"
                    onClick={() => setRating(star)}
                    style={{ background: 'none', border: 'none', padding: 4 }}
                  >
                    <Star size={28} fill={star <= rating ? '#F59E0B' : 'none'} color={star <= rating ? '#F59E0B' : '#CBD5E1'} />
                  </button>
                ))}
              </div>
            </div>

            <div className="form-group">
              <label className="form-label">Your Message</label>
              <textarea
                className="form-textarea"
                rows={4}
                placeholder="Write your feedback here..."
                value={message}
                onChange={(e) => setMessage(e.target.value)}
                required
              />
            </div>

            <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
              <Send size={16} /> {submitting ? 'Submitting...' : 'Submit Feedback'}
            </button>
          </form>
        </div>
      </div>
    </UserLayout>
  );
}
