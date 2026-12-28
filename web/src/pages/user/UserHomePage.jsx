import React, { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { RefreshCw, Gauge, ArrowRight } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import apiClient, { resolveMediaUrl, getMachineFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

function getStatusBadge(status = '') {
  const s = status.trim().toLowerCase();
  if (s === 'running' || s === 'active' || s === 'available') {
    return { cls: 'status-available', label: 'Available' };
  }
  return { cls: 'status-unavailable', label: 'Not Available' };
}

export default function UserHomePage() {
  const { syncTick, triggerSync } = useSync();
  const navigate = useNavigate();
  const [machines, setMachines] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiClient
      .get('user/machine_list.php')
      .then((res) => {
        if (Array.isArray(res.data)) {
          setMachines(res.data);
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));
  }, [syncTick]);

  return (
    <UserLayout>
      <div className="page-header">
        <div>
          <h1 className="page-title">Machine Status</h1>
          <p className="page-subtitle">Real-time operational monitoring for your facility.</p>
        </div>
        <button type="button" className="btn btn-secondary btn-sm" onClick={triggerSync}>
          <RefreshCw size={15} /> Refresh
        </button>
      </div>

      {loading ? (
        <div className="card">Loading machines...</div>
      ) : machines.length === 0 ? (
        <div className="card">No machines configured yet.</div>
      ) : (
        <div className="grid-2">
          {machines.map((m) => {
            const name = m.machine_name || m.name || `Machine #${m.id}`;
            const status = m.machine_status || m.status || 'Stopped';
            const badge = getStatusBadge(status);
            const imgSrc = resolveMediaUrl(m.image || m.machine_image, getMachineFallbackImage(name));
            return (
              <div
                key={m.id}
                className="card card-interactive"
                onClick={() => navigate(`/user/machines/${m.id}`, { state: { machine: m } })}
                style={{ display: 'flex', flexDirection: 'column', gap: 14 }}
              >
                <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                  <img
                    src={imgSrc}
                    alt={name}
                    style={{ width: 68, height: 68, borderRadius: 16, objectFit: 'cover', background: '#f1f5f9' }}
                    onError={(e) => {
                      e.currentTarget.src = getMachineFallbackImage(name);
                    }}
                  />
                  <div style={{ flex: 1, minWidth: 0 }}>
                    <div style={{ fontWeight: 700, fontSize: 17, marginBottom: 6 }}>{name}</div>
                    <span className={`status-pill ${badge.cls}`}>{badge.label}</span>
                  </div>
                </div>

                <div
                  style={{
                    display: 'flex',
                    justifyContent: 'space-between',
                    fontSize: 13,
                    color: '#718096',
                    borderTop: '1px solid #f1f5f9',
                    paddingTop: 12,
                  }}
                >
                  <span style={{ display: 'inline-flex', alignItems: 'center', gap: 6 }}>
                    <Gauge size={15} />
                    {m.min_capacity || 0} - {m.max_capacity || 0} {m.unit || 'KG/HR'}
                  </span>
                  <span style={{ color: '#4F7E1C', fontWeight: 600, display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                    Details <ArrowRight size={14} />
                  </span>
                </div>
              </div>
            );
          })}
        </div>
      )}
    </UserLayout>
  );
}
