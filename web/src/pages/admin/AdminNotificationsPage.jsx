import React, { useEffect, useState } from 'react';
import { Bell, Check, Trash2 } from 'lucide-react';
import AdminLayout from '../../components/AdminLayout';
import apiClient from '../../api/client';
import { useAuth } from '../../context/AuthContext';
import { useSync } from '../../context/SyncContext';

export default function AdminNotificationsPage() {
  const { user } = useAuth();
  const { syncTick, triggerSync } = useSync();
  const [notifications, setNotifications] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    if (!user?.id) return;
    apiClient
      .get(`notifications/list.php?user_id=${user.id}`)
      .then((res) => {
        if (res.data?.status === 'success') setNotifications(res.data.notifications || []);
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [user?.id, syncTick]);

  const markRead = async (id) => {
    const fd = new URLSearchParams();
    fd.append('id', String(id));
    await apiClient.post('notifications/mark_read.php', fd);
    triggerSync();
  };

  const deleteNotif = async (id) => {
    await apiClient.post('notifications/delete.php', { id });
    triggerSync();
  };

  return (
    <AdminLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Admin Notifications</h1>
          <p className="page-subtitle">Real-time customer orders, UPI submissions, and feedback alerts.</p>
        </div>
      </div>

      {loading ? (
        <div className="card">Loading notifications...</div>
      ) : notifications.length === 0 ? (
        <div className="card">No notifications yet.</div>
      ) : (
        <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
          {notifications.map((n) => (
            <div
              key={n.id}
              className="card"
              style={{
                display: 'flex',
                alignItems: 'flex-start',
                gap: 14,
                borderLeft: n.is_read === 0 ? '4px solid #4F7E1C' : '4px solid transparent',
              }}
            >
              <div style={{ padding: 10, borderRadius: 12, background: '#EDF5E9', color: '#4F7E1C' }}>
                <Bell size={20} />
              </div>
              <div style={{ flex: 1 }}>
                <div style={{ fontWeight: 700, fontSize: 16 }}>{n.title}</div>
                <div style={{ fontSize: 14, color: '#4A5568', marginTop: 4 }}>{n.message}</div>
                <div style={{ fontSize: 12, color: '#A0AEC0', marginTop: 6 }}>{n.created_at}</div>
              </div>
              <div style={{ display: 'flex', gap: 6 }}>
                {n.is_read === 0 && (
                  <button type="button" className="btn btn-secondary btn-sm" onClick={() => markRead(n.id)}>
                    <Check size={15} />
                  </button>
                )}
                <button type="button" className="btn btn-danger btn-sm" onClick={() => deleteNotif(n.id)}>
                  <Trash2 size={15} />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </AdminLayout>
  );
}
