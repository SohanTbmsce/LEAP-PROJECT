'use client';

import { useEffect, useState } from 'react';
import { useRouter } from 'next/navigation';
import Link from 'next/link';
import { metricsApi } from '@/lib/api';
import { MetricsSummary } from '@/lib/api';

export default function DashboardPage() {
  const router = useRouter();
  const [metrics, setMetrics] = useState<MetricsSummary | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    const token = localStorage.getItem('token');
    if (!token) {
      router.push('/login');
      return;
    }

    loadMetrics();
  }, [router]);

  const loadMetrics = async () => {
    try {
      const data = await metricsApi.getSummary();
      setMetrics(data);
    } catch (err) {
      console.error('Failed to load metrics:', err);
    } finally {
      setLoading(false);
    }
  };

  const handleLogout = () => {
    localStorage.removeItem('token');
    router.push('/login');
  };

  if (loading) {
    return <div className="container">Loading...</div>;
  }

  return (
    <div className="container">
      <header style={{ 
        display: 'flex', 
        justifyContent: 'space-between', 
        alignItems: 'center',
        marginBottom: '30px',
        paddingBottom: '20px',
        borderBottom: '2px solid #ddd'
      }}>
        <h1>API Monitoring Dashboard</h1>
        <button onClick={handleLogout} className="btn btn-secondary">
          Logout
        </button>
      </header>

      <nav style={{ 
        display: 'flex', 
        gap: '10px', 
        marginBottom: '30px',
        paddingBottom: '20px',
        borderBottom: '1px solid #ddd'
      }}>
        <Link href="/dashboard" className="btn btn-primary">Dashboard</Link>
        <Link href="/dashboard/logs" className="btn btn-secondary">Logs</Link>
        <Link href="/dashboard/alerts" className="btn btn-secondary">Alerts</Link>
        <Link href="/dashboard/incidents" className="btn btn-secondary">Incidents</Link>
      </nav>

      {metrics && (
        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: '20px' }}>
          <div className="card">
            <h3>Total Requests</h3>
            <p style={{ fontSize: '32px', fontWeight: 'bold', marginTop: '10px' }}>
              {metrics.totalRequests.toLocaleString()}
            </p>
          </div>
          <div className="card">
            <h3>Slow APIs (&gt;500ms)</h3>
            <p style={{ fontSize: '32px', fontWeight: 'bold', marginTop: '10px', color: '#ffc107' }}>
              {metrics.slowApiCount.toLocaleString()}
            </p>
          </div>
          <div className="card">
            <h3>Broken APIs (5xx)</h3>
            <p style={{ fontSize: '32px', fontWeight: 'bold', marginTop: '10px', color: '#dc3545' }}>
              {metrics.brokenApiCount.toLocaleString()}
            </p>
          </div>
          <div className="card">
            <h3>Rate Limit Violations</h3>
            <p style={{ fontSize: '32px', fontWeight: 'bold', marginTop: '10px', color: '#17a2b8' }}>
              {metrics.rateLimitViolations.toLocaleString()}
            </p>
          </div>
          <div className="card">
            <h3>Average Latency</h3>
            <p style={{ fontSize: '32px', fontWeight: 'bold', marginTop: '10px' }}>
              {metrics.averageLatency.toFixed(2)}ms
            </p>
          </div>
        </div>
      )}
    </div>
  );
}

