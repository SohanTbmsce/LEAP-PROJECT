'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { alertsApi, Alert } from '@/lib/api';
import { format } from 'date-fns';

export default function AlertsPage() {
  const router = useRouter();
  const [alerts, setAlerts] = useState<Alert[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [filters, setFilters] = useState({
    serviceName: '',
    type: '',
    resolved: '',
  });

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      router.push('/login');
      return;
    }

    loadAlerts();
  }, [page, filters]);

  const loadAlerts = async () => {
    setLoading(true);
    try {
      const params: any = {
        page,
        size: 20,
      };

      if (filters.serviceName) params.serviceName = filters.serviceName;
      if (filters.type) params.type = filters.type;
      if (filters.resolved !== '') params.resolved = filters.resolved === 'true';

      const data = await alertsApi.getAlerts(params);
      setAlerts(data.content);
      setTotalPages(data.totalPages);
    } catch (err) {
      console.error('Failed to load alerts:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleFilterChange = (key: string, value: any) => {
    setFilters({ ...filters, [key]: value });
    setPage(0);
  };

  const getSeverityBadge = (severity: string) => {
    const badges: Record<string, string> = {
      LOW: 'badge-info',
      MEDIUM: 'badge-warning',
      HIGH: 'badge-danger',
      CRITICAL: 'badge-danger',
    };
    return <span className={`badge ${badges[severity] || 'badge-info'}`}>{severity}</span>;
  };

  const getTypeBadge = (type: string) => {
    const colors: Record<string, string> = {
      SLOW_REQUEST: 'badge-warning',
      ERROR_5XX: 'badge-danger',
      RATE_LIMIT_HIT: 'badge-info',
    };
    return <span className={`badge ${colors[type] || 'badge-info'}`}>{type}</span>;
  };

  return (
    <div className="container">
      <header style={{ 
        display: 'flex', 
        justifyContent: 'space-between', 
        alignItems: 'center',
        marginBottom: '30px'
      }}>
        <h1>Alerts</h1>
        <Link href="/dashboard" className="btn btn-secondary">Back to Dashboard</Link>
      </header>

      <div className="card">
        <h2>Filters</h2>
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(200px, 1fr))', gap: '15px' }}>
          <div className="form-group">
            <label>Service Name</label>
            <input
              type="text"
              value={filters.serviceName}
              onChange={(e) => handleFilterChange('serviceName', e.target.value)}
              placeholder="Filter by service"
            />
          </div>
          <div className="form-group">
            <label>Type</label>
            <select
              value={filters.type}
              onChange={(e) => handleFilterChange('type', e.target.value)}
            >
              <option value="">All Types</option>
              <option value="SLOW_REQUEST">Slow Request</option>
              <option value="ERROR_5XX">5xx Error</option>
              <option value="RATE_LIMIT_HIT">Rate Limit Hit</option>
            </select>
          </div>
          <div className="form-group">
            <label>Resolved</label>
            <select
              value={filters.resolved}
              onChange={(e) => handleFilterChange('resolved', e.target.value)}
            >
              <option value="">All</option>
              <option value="true">Resolved</option>
              <option value="false">Unresolved</option>
            </select>
          </div>
        </div>
      </div>

      {loading ? (
        <div>Loading alerts...</div>
      ) : (
        <>
          <div className="card">
            <table className="table">
              <thead>
                <tr>
                  <th>Timestamp</th>
                  <th>Type</th>
                  <th>Service</th>
                  <th>Endpoint</th>
                  <th>Severity</th>
                  <th>Message</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {alerts.map((alert) => (
                  <tr key={alert.id}>
                    <td>{format(new Date(alert.timestamp), 'yyyy-MM-dd HH:mm:ss')}</td>
                    <td>{getTypeBadge(alert.type)}</td>
                    <td>{alert.serviceName}</td>
                    <td>{alert.endpoint || 'N/A'}</td>
                    <td>{getSeverityBadge(alert.severity)}</td>
                    <td>{alert.message}</td>
                    <td>
                      {alert.resolved ? (
                        <span className="badge badge-success">Resolved</span>
                      ) : (
                        <span className="badge badge-warning">Open</span>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
            <button
              className="btn btn-secondary"
              onClick={() => setPage(page - 1)}
              disabled={page === 0}
            >
              Previous
            </button>
            <span>Page {page + 1} of {totalPages}</span>
            <button
              className="btn btn-secondary"
              onClick={() => setPage(page + 1)}
              disabled={page >= totalPages - 1}
            >
              Next
            </button>
          </div>
        </>
      )}
    </div>
  );
}

