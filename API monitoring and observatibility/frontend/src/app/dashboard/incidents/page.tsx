'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { incidentsApi, Incident } from '@/lib/api';
import { format } from 'date-fns';

export default function IncidentsPage() {
  const router = useRouter();
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [loading, setLoading] = useState(true);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [resolvingId, setResolvingId] = useState<string | null>(null);
  const [error, setError] = useState('');

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      router.push('/login');
      return;
    }

    loadIncidents();
  }, [page]);

  const loadIncidents = async () => {
    setLoading(true);
    try {
      const data = await incidentsApi.getIncidents({ page, size: 20 });
      setIncidents(data.content);
      setTotalPages(data.totalPages);
    } catch (err) {
      console.error('Failed to load incidents:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleResolve = async (incident: Incident) => {
    setResolvingId(incident.id!);
    setError('');

    try {
      await incidentsApi.resolve(incident.id!, incident.version);
      await loadIncidents(); // Reload to get updated data
    } catch (err: any) {
      if (err.response?.status === 409) {
        setError('Version conflict! The incident was modified by another user. Please refresh and try again.');
        await loadIncidents(); // Reload to get latest version
      } else {
        setError('Failed to resolve incident: ' + (err.response?.data?.message || err.message));
      }
    } finally {
      setResolvingId(null);
    }
  };

  const getStatusBadge = (status: string) => {
    const badges: Record<string, string> = {
      OPEN: 'badge-warning',
      IN_PROGRESS: 'badge-info',
      RESOLVED: 'badge-success',
      CLOSED: 'badge-secondary',
    };
    return <span className={`badge ${badges[status] || 'badge-info'}`}>{status}</span>;
  };

  return (
    <div className="container">
      <header style={{ 
        display: 'flex', 
        justifyContent: 'space-between', 
        alignItems: 'center',
        marginBottom: '30px'
      }}>
        <h1>Incidents</h1>
        <Link href="/dashboard" className="btn btn-secondary">Back to Dashboard</Link>
      </header>

      {error && (
        <div className="card" style={{ background: '#f8d7da', color: '#721c24', marginBottom: '20px' }}>
          {error}
        </div>
      )}

      {loading ? (
        <div>Loading incidents...</div>
      ) : (
        <>
          <div className="card">
            <table className="table">
              <thead>
                <tr>
                  <th>Title</th>
                  <th>Service</th>
                  <th>Severity</th>
                  <th>Status</th>
                  <th>Created At</th>
                  <th>Resolved At</th>
                  <th>Resolved By</th>
                  <th>Version</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {incidents.map((incident) => (
                  <tr key={incident.id}>
                    <td>{incident.title}</td>
                    <td>{incident.serviceName}</td>
                    <td>
                      <span className={`badge badge-${incident.severity === 'CRITICAL' || incident.severity === 'HIGH' ? 'danger' : 'warning'}`}>
                        {incident.severity}
                      </span>
                    </td>
                    <td>{getStatusBadge(incident.status)}</td>
                    <td>{format(new Date(incident.createdAt), 'yyyy-MM-dd HH:mm:ss')}</td>
                    <td>{incident.resolvedAt ? format(new Date(incident.resolvedAt), 'yyyy-MM-dd HH:mm:ss') : 'N/A'}</td>
                    <td>{incident.resolvedBy || 'N/A'}</td>
                    <td>{incident.version}</td>
                    <td>
                      {incident.status !== 'RESOLVED' && (
                        <button
                          className="btn btn-primary"
                          onClick={() => handleResolve(incident)}
                          disabled={resolvingId === incident.id}
                        >
                          {resolvingId === incident.id ? 'Resolving...' : 'Resolve'}
                        </button>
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

