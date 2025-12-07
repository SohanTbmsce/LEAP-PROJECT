import axios from 'axios';

const API_URL = process.env.NEXT_PUBLIC_API_URL || 'http://localhost:8080';

const api = axios.create({
  baseURL: API_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Add token to requests
api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

export interface ApiLog {
  id?: string;
  endpoint: string;
  method: string;
  requestSize: number;
  responseSize: number;
  status: number;
  latency: number;
  timestamp: string;
  serviceName: string;
  rateLimitHit: boolean;
}

export interface Alert {
  id?: string;
  type: 'SLOW_REQUEST' | 'ERROR_5XX' | 'RATE_LIMIT_HIT';
  serviceName: string;
  endpoint?: string;
  message: string;
  severity: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  timestamp: string;
  resolved: boolean;
  resolvedAt?: string;
}

export interface Incident {
  id?: string;
  version: number;
  alertId: string;
  serviceName: string;
  title: string;
  description: string;
  severity: string;
  status: 'OPEN' | 'IN_PROGRESS' | 'RESOLVED' | 'CLOSED';
  createdAt: string;
  updatedAt: string;
  resolvedAt?: string;
  resolvedBy?: string;
}

export interface MetricsSummary {
  slowApiCount: number;
  brokenApiCount: number;
  averageLatency: number;
  rateLimitViolations: number;
  totalRequests: number;
  timeRange: {
    start: string;
    end: string;
  };
}

export const authApi = {
  login: async (username: string, password: string) => {
    const response = await api.post('/api/auth/login', { username, password });
    return response.data;
  },
};

export const logsApi = {
  getLogs: async (params: {
    serviceName?: string;
    endpoint?: string;
    status?: number;
    slowOnly?: boolean;
    error5xxOnly?: boolean;
    rateLimitHitOnly?: boolean;
    startTime?: string;
    endTime?: string;
    page?: number;
    size?: number;
  }) => {
    const response = await api.get('/api/logs', { params });
    return response.data;
  },
};

export const alertsApi = {
  getAlerts: async (params: {
    serviceName?: string;
    type?: string;
    resolved?: boolean;
    page?: number;
    size?: number;
  }) => {
    const response = await api.get('/api/logs/alerts', { params });
    return response.data;
  },
};

export const metricsApi = {
  getSummary: async (params?: {
    serviceName?: string;
    startTime?: string;
    endTime?: string;
  }) => {
    const response = await api.get('/api/metrics/summary', { params });
    return response.data;
  },
};

export const incidentsApi = {
  getIncidents: async (params?: {
    serviceName?: string;
    status?: string;
    page?: number;
    size?: number;
  }) => {
    const response = await api.get('/api/incidents', { params });
    return response.data;
  },
  getIncident: async (id: string) => {
    const response = await api.get(`/api/incidents/${id}`);
    return response.data;
  },
  createFromAlert: async (alertId: string) => {
    const response = await api.post(`/api/incidents/from-alert/${alertId}`);
    return response.data;
  },
  resolve: async (id: string, version: number) => {
    const response = await api.post(`/api/incidents/${id}/resolve`, { version });
    return response.data;
  },
};

export default api;

