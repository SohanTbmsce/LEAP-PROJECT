'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { logsApi, ApiLog } from '@/lib/api';
import { format } from 'date-fns';

export default function LogsPage() {
  const router = useRouter();
  const [logs, setLogs] = useState<ApiLog[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [filters, setFilters] = useState({
    serviceName: '',
    endpoint: '',
    status: '',
    slowOnly: false,
    error5xxOnly: false,
    rateLimitHitOnly: false,
  });

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      router.push('/login');
      return;
    }

    loadLogs();
  }, [page, filters]);

  const loadLogs = async () => {
    setLoading(true);
    try {
      const params: any = {
        page,
        size: 20,
      };

      if (filters.serviceName) params.serviceName = filters.serviceName;
      if (filters.endpoint) params.endpoint = filters.endpoint;
      if (filters.status) params.status = parseInt(filters.status);
      if (filters.slowOnly) params.slowOnly = true;
      if (filters.error5xxOnly) params.error5xxOnly = true;
      if (filters.rateLimitHitOnly) params.rateLimitHitOnly = true;

      const data = await logsApi.getLogs(params);
      setLogs(data.content);
      setTotalPages(data.totalPages);
    } catch (err) {
      console.error('Failed to load logs:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleFilterChange = (key: string, value: any) => {
    setFilters({ ...filters, [key]: value });
    setPage(0);
  };

  const getStatusBadge = (status: number) => {
    if (status >= 200 && status < 300) {
      return <span className="badge badge-success">{status}</span>;
    } else if (status >= 300 && status < 400) {
      return <span className="badge badge-info">{status}</span>;
    } else if (status >= 400 && status < 500) {
      return <span className="badge badge-warning">{status}</span>;
    } else {
      return <span className="badge badge-danger">{status}</span>;
    }
  };

  return (
    <div className="container">
      <header style={{ 
        display: 'flex', 
        justifyContent: 'space-between', 
        alignItems: 'center',
        marginBottom: '30px'
      }}>
        <h1>API Logs Explorer</h1>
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
            <label>Endpoint</label>
            <input
              type="text"
              value={filters.endpoint}
              onChange={(e) => handleFilterChange('endpoint', e.target.value)}
              placeholder="Filter by endpoint"
            />
          </div>
          <div className="form-group">
            <label>Status Code</label>
            <input
              type="number"
              value={filters.status}
              onChange={(e) => handleFilterChange('status', e.target.value)}
              placeholder="Filter by status"
            />
          </div>
          <div className="form-group">
            <label>
              <input
                type="checkbox"
                checked={filters.slowOnly}
                onChange={(e) => handleFilterChange('slowOnly', e.target.checked)}
              />
              {' '}Slow Only (&gt;500ms)
            </label>
          </div>
          <div className="form-group">
            <label>
              <input
                type="checkbox"
                checked={filters.error5xxOnly}
                onChange={(e) => handleFilterChange('error5xxOnly', e.target.checked)}
              />
              {' '}5xx Errors Only
            </label>
          </div>
          <div className="form-group">
            <label>
              <input
                type="checkbox"
                checked={filters.rateLimitHitOnly}
                onChange={(e) => handleFilterChange('rateLimitHitOnly', e.target.checked)}
              />
              {' '}Rate Limit Hits Only
            </label>
          </div>
        </div>
      </div>

      {loading ? (
        <div>Loading logs...</div>
      ) : (
        <>
          <div className="card">
            <table className="table">
              <thead>
                <tr>
                  <th>Timestamp</th>
                  <th>Service</th>
                  <th>Method</th>
                  <th>Endpoint</th>
                  <th>Status</th>
                  <th>Latency (ms)</th>
                  <th>Request Size</th>
                  <th>Response Size</th>
                  <th>Rate Limit</th>
                </tr>
              </thead>
              <tbody>
                {logs.map((log) => (
                  <tr key={log.id}>
                    <td>{format(new Date(log.timestamp), 'yyyy-MM-dd HH:mm:ss')}</td>
                    <td>{log.serviceName}</td>
                    <td>{log.method}</td>
                    <td>{log.endpoint}</td>
                    <td>{getStatusBadge(log.status)}</td>
                    <td style={{ color: log.latency > 500 ? '#dc3545' : 'inherit' }}>
                      {log.latency}
                    </td>
                    <td>{log.requestSize}</td>
                    <td>{log.responseSize}</td>
                    <td>
                      {log.rateLimitHit && (
                        <span className="badge badge-danger">Hit</span>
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

