import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Cpu, ShoppingBag, ClipboardList, MessageSquare, Trash2, Crown, Settings } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import ConfirmModal from '../../components/ConfirmModal';
import apiClient from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useSync } from '../../context/SyncContext';

export default function AdminDashboardPage() {
  const { user } = useAuth();
  const { syncTick, triggerSync } = useSync();
  const navigate = useNavigate();
  const [data, setData] = useState(null);
  const [loading, setLoading] = useState(true);
  const [deleteTarget, setDeleteTarget] = useState(null);
  const [clearAllOpen, setClearAllOpen] = useState(false);
  const [busy, setBusy] = useState(false);

  useEffect(() => {
    apiClient
      .get('admin/dashboard.php')
      .then((res) => {
        if (res.data?.status === 'success') {
          setData(res.data.data);
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  const performDeleteActivity = async (activityId, clearAll) => {
    setBusy(true);
    try {
      await apiClient.post(
        'admin/activity_delete.php',
        clearAll ? { clear_all: true } : { activity_id: activityId }
      );
      triggerSync();
    } finally {
      setBusy(false);
      setDeleteTarget(null);
      setClearAllOpen(false);
    }
  };

  const totalMachines =
    data?.total_machines > 0
      ? data.total_machines
      : (data?.active_machines ?? 0) + (data?.inactive_machines ?? 0);

  return (
    <AdminLayout>
      {/* Welcome Back Admin Card (non-clickable, matching AdminMainActivity) */}
      <div
        className="card"
        style={{
          background: 'linear-gradient(135deg, #F0F9EC 0%, #E1F3DA 100%)',
          border: '1px solid #DCECD6',
          marginBottom: 14,
          display: 'flex',
          alignItems: 'center',
          gap: 16,
          padding: 16,
        }}
      >
        <img
          src="/assets/ic_rice_machine.webp"
          alt="MillX"
          style={{ width: 96, height: 76, borderRadius: 14, objectFit: 'cover', flexShrink: 0 }}
        />
        <div style={{ width: 2, height: 56, background: '#84B876', flexShrink: 0 }} />
        <div>
          <div style={{ fontSize: 13, fontWeight: 700, color: '#2D3748' }}>Welcome Back,</div>
          <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
            <span style={{ fontSize: 22, fontWeight: 800, color: '#1A202C' }}>
              {user?.name?.trim() || 'Admin'}
            </span>
            <Crown size={20} color="#D97706" fill="#F59E0B" />
          </div>
          <div style={{ fontSize: 12, color: '#4A5568', fontStyle: 'italic', marginTop: 2 }}>
            Manage. Monitor. Grow.
          </div>
        </div>
      </div>

      {/* Machine Summary Card (single KPI card from AdminMainActivity) */}
      <div
        className="card card-interactive"
        onClick={() => navigate('/admin/machines')}
        style={{
          display: 'flex',
          alignItems: 'center',
          justifyContent: 'space-between',
          padding: '14px 18px',
          marginBottom: 14,
          border: '1px solid #E2EFE0',
        }}
      >
        <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
          <div
            style={{
              width: 44,
              height: 44,
              borderRadius: '50%',
              background: '#2E7D22',
              color: '#fff',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <Settings size={20} />
          </div>
          <div>
            <div style={{ fontWeight: 700, fontSize: 14, color: '#1F2937' }}>Total Machines</div>
            <div style={{ fontWeight: 700, fontSize: 12, color: '#2E7D22' }}>
              Active: {data?.active_machines ?? 0}
            </div>
          </div>
        </div>
        <div style={{ fontSize: 28, fontWeight: 800, color: '#1E6F1D' }}>{totalMachines}</div>
      </div>

      {/* Exact 4 Admin Dashboard Action Cards: Machine Details, Products, Customer Orders, Feedback */}
      <div className="grid-2" style={{ marginBottom: 20 }}>
        <div
          className="card card-interactive"
          onClick={() => navigate('/admin/machines')}
          style={{ display: 'flex', alignItems: 'center', gap: 12, border: '1px solid #E2EFE0', padding: 16 }}
        >
          <div
            style={{
              width: 46,
              height: 46,
              borderRadius: '50%',
              background: '#E8F5E5',
              color: '#2E7D22',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <Cpu size={22} />
          </div>
          <div style={{ fontWeight: 700, fontSize: 16, color: '#1F2937' }}>Machine Details</div>
        </div>

        <div
          className="card card-interactive"
          onClick={() => navigate('/admin/prices')}
          style={{ display: 'flex', alignItems: 'center', gap: 12, border: '1px solid #E2EFE0', padding: 16 }}
        >
          <div
            style={{
              width: 46,
              height: 46,
              borderRadius: '50%',
              background: '#E8F5E5',
              color: '#2E7D22',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <ShoppingBag size={22} />
          </div>
          <div style={{ fontWeight: 700, fontSize: 16, color: '#1F2937' }}>Products</div>
        </div>

        <div
          className="card card-interactive"
          onClick={() => navigate('/admin/orders')}
          style={{
            display: 'flex',
            alignItems: 'center',
            justifyContent: 'space-between',
            gap: 12,
            border: '1px solid #E2EFE0',
            padding: 16,
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 12 }}>
            <div
              style={{
                width: 46,
                height: 46,
                borderRadius: '50%',
                background: '#E8F5E5',
                color: '#2E7D22',
                display: 'flex',
                alignItems: 'center',
                justifyContent: 'center',
                flexShrink: 0,
              }}
            >
              <ClipboardList size={22} />
            </div>
            <div style={{ fontWeight: 700, fontSize: 16, color: '#1F2937' }}>Customer Orders</div>
          </div>
          {(data?.orders_count ?? 0) > 0 && (
            <span className="status-pill status-repair">{data.orders_count}</span>
          )}
        </div>

        <div
          className="card card-interactive"
          onClick={() => navigate('/admin/feedback')}
          style={{ display: 'flex', alignItems: 'center', gap: 12, border: '1px solid #E2EFE0', padding: 16 }}
        >
          <div
            style={{
              width: 46,
              height: 46,
              borderRadius: '50%',
              background: '#E8F5E5',
              color: '#2E7D22',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              flexShrink: 0,
            }}
          >
            <MessageSquare size={22} />
          </div>
          <div style={{ fontWeight: 700, fontSize: 16, color: '#1F2937' }}>Feedback</div>
        </div>
      </div>

      {/* Recent Activity */}
      <div className="card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <h3 style={{ margin: 0, fontSize: 18, fontWeight: 800 }}>Recent Activity</h3>
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="btn btn-secondary btn-sm" onClick={() => navigate('/admin/notifications')}>
              View All
            </button>
            {data?.recent_activity?.length > 0 && (
              <button type="button" className="btn btn-danger btn-sm" onClick={() => setClearAllOpen(true)}>
                Clear
              </button>
            )}
          </div>
        </div>

        {loading && !data ? (
          <div style={{ color: '#718096', fontSize: 14 }}>Loading recent activity...</div>
        ) : !data?.recent_activity || data.recent_activity.length === 0 ? (
          <div style={{ color: '#718096', fontSize: 14 }}>No recent activity</div>
        ) : (
          <div style={{ display: 'flex', flexDirection: 'column', gap: 10 }}>
            {data.recent_activity.map((act) => (
              <div
                key={act.activity_id}
                style={{
                  display: 'flex',
                  alignItems: 'flex-start',
                  justifyContent: 'space-between',
                  gap: 10,
                  padding: 12,
                  borderRadius: 14,
                  background: '#F8F9FA',
                }}
              >
                <div>
                  <div style={{ fontWeight: 700, fontSize: 14 }}>{act.title}</div>
                  <div style={{ fontSize: 13, color: '#4A5568', marginTop: 2 }}>{act.description}</div>
                  <div style={{ fontSize: 11, color: '#A0AEC0', marginTop: 4 }}>{act.created_at}</div>
                </div>
                <button
                  type="button"
                  className="icon-btn"
                  style={{ color: '#E53E3E' }}
                  onClick={() => setDeleteTarget(act)}
                  title="Delete Activity"
                >
                  <Trash2 size={16} />
                </button>
              </div>
            ))}
          </div>
        )}
      </div>

      <ConfirmModal
        open={Boolean(deleteTarget)}
        title="Delete Activity"
        message="Are you sure you want to remove this activity?"
        confirmText="Delete"
        danger
        loading={busy}
        onConfirm={() => performDeleteActivity(deleteTarget.activity_id, false)}
        onCancel={() => setDeleteTarget(null)}
      />

      <ConfirmModal
        open={clearAllOpen}
        title="Clear History"
        message="Are you sure you want to clear all recent activity history?"
        confirmText="Clear History"
        danger
        loading={busy}
        onConfirm={() => performDeleteActivity(0, true)}
        onCancel={() => setClearAllOpen(false)}
      />
    </AdminLayout>
  );
}
