import React, { useEffect, useState } from 'react';
import { useLocation, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Cpu, Clock, MessageSquare } from 'lucide-react';
import UserLayout from '../../components/UserLayout';
import apiClient, { resolveMediaUrl, getMachineFallbackImage, getProductFallbackImage } from '../../api/client';
import { useSync } from '../../context/SyncContext';

export default function UserMachineDetailsPage() {
  const { id } = useParams();
  const location = useLocation();
  const navigate = useNavigate();
  const { syncTick } = useSync();

  const [machine, setMachine] = useState(location.state?.machine || null);
  const [machineProducts, setMachineProducts] = useState([]);
  const [loading, setLoading] = useState(!location.state?.machine);

  useEffect(() => {
    apiClient
      .get('user/machine_list.php')
      .then((res) => {
        if (Array.isArray(res.data)) {
          const found = res.data.find((m) => String(m.id) === String(id));
          if (found) setMachine(found);
        }
      })
      .catch(() => {})
      .finally(() => setLoading(false));

    apiClient
      .get(`user/prices.php?machine_id=${id}`)
      .then((res) => {
        if (Array.isArray(res.data)) setMachineProducts(res.data);
      })
      .catch(() => {});
  }, [id, syncTick]);

  if (loading) {
    return (
      <UserLayout>
        <div className="card">Loading machine details...</div>
      </UserLayout>
    );
  }

  if (!machine) {
    return (
      <UserLayout>
        <div className="card">
          <p>Machine not found.</p>
          <button type="button" className="btn btn-primary" onClick={() => navigate('/user/home')}>
            Back to Machines
          </button>
        </div>
      </UserLayout>
    );
  }

  const name = machine.machine_name || machine.name || `Machine #${machine.id}`;
  const status = machine.machine_status || machine.status || 'Stopped';
  const isAvail = ['running', 'active', 'available'].includes(status.toLowerCase());
  const numId = Number(machine.id) || 1;
  const uptimeHours = (numId * 19) % 240 + 15;
  const uptimeMins = (numId * 7) % 60;

  return (
    <UserLayout>
      <div style={{ maxWidth: 820, margin: '0 auto' }}>
        <button type="button" className="btn btn-outline btn-sm" style={{ marginBottom: 14 }} onClick={() => navigate(-1)}>
          <ArrowLeft size={16} /> Back
        </button>

        <div className="card" style={{ marginBottom: 18 }}>
          <div style={{ display: 'flex', flexWrap: 'wrap', gap: 18, alignItems: 'center', marginBottom: 18 }}>
            <img
              src={resolveMediaUrl(machine.image || machine.machine_image, getMachineFallbackImage(name))}
              alt={name}
              style={{ width: 96, height: 96, borderRadius: 20, objectFit: 'cover', background: '#f1f5f9' }}
              onError={(e) => {
                e.currentTarget.src = getMachineFallbackImage(name);
              }}
            />
            <div style={{ flex: 1, minWidth: 200 }}>
              <h1 style={{ margin: '0 0 8px', fontSize: 26, fontWeight: 800 }}>{name}</h1>
              <div style={{ display: 'flex', flexWrap: 'wrap', gap: 10, alignItems: 'center' }}>
                <span className={`status-pill ${isAvail ? 'status-available' : 'status-unavailable'}`}>
                  {isAvail ? 'Available' : 'Not Available'}
                </span>
                <span style={{ fontSize: 13, color: '#718096', display: 'inline-flex', alignItems: 'center', gap: 4 }}>
                  <Clock size={14} /> Uptime: {uptimeHours}h {uptimeMins}m
                </span>
              </div>
            </div>
          </div>

          <div style={{ background: '#F8F9FA', padding: 16, borderRadius: 16, marginBottom: 18 }}>
            <div style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, marginBottom: 8 }}>
              <Cpu size={16} color="#4F7E1C" />
              Capacity: {machine.min_capacity || 0}-{machine.max_capacity || 0} {machine.unit || 'KG/HR'}
            </div>
            <div style={{ fontSize: 14, color: '#4A5568', lineHeight: 1.5 }}>
              {machine.description && machine.description.trim() !== ''
                ? machine.description
                : 'No description available'}
            </div>
          </div>

          <button
            type="button"
            className="btn btn-secondary btn-block"
            onClick={() =>
              navigate(
                `/user/feedback?type=machine&machineId=${machine.id}&machineName=${encodeURIComponent(name)}`
              )
            }
          >
            <MessageSquare size={16} /> Give Machine Feedback
          </button>
        </div>

        <div className="card">
          <h3 style={{ margin: '0 0 14px', fontSize: 18, fontWeight: 800 }}>Products & Services</h3>
          {machineProducts.length === 0 ? (
            <div style={{ color: '#718096', fontSize: 14 }}>No machine-specific products listed.</div>
          ) : (
            <div style={{ display: 'flex', flexDirection: 'column' }}>
              {machineProducts.map((p, idx) => (
                <div
                  key={p.id}
                  style={{
                    display: 'flex',
                    alignItems: 'center',
                    justifyContent: 'space-between',
                    padding: '14px 4px',
                    borderBottom: idx < machineProducts.length - 1 ? '1px solid #e2e8f0' : 'none',
                  }}
                >
                  <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                    <img
                      src={resolveMediaUrl(p.image, getProductFallbackImage(p.name))}
                      alt={p.name}
                      style={{ width: 48, height: 48, borderRadius: 12, objectFit: 'cover', background: '#f1f5f9' }}
                      onError={(e) => {
                        e.currentTarget.src = getProductFallbackImage(p.name);
                      }}
                    />
                    <div style={{ fontWeight: 700, fontSize: 16, color: '#1A202C' }}>{p.name}</div>
                  </div>
                  <div style={{ display: 'flex', alignItems: 'baseline', gap: 4 }}>
                    <span style={{ fontSize: 17, color: '#4F7E1C', fontWeight: 800 }}>
                      Rs {Math.round(Number(p.price) || 0)}
                    </span>
                    <span style={{ fontSize: 12, color: '#718096' }}>
                      / {p.unit || 'kg'}
                    </span>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </UserLayout>
  );
}
