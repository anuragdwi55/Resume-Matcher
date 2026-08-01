import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_URL || '',
  headers: { 'Content-Type': 'application/json' },
});

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('accessToken');
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

api.interceptors.response.use(
  (res) => res,
  (err) => {
    if (err.response?.status === 401) {
      localStorage.removeItem('accessToken');
      localStorage.removeItem('user');
      if (!window.location.pathname.startsWith('/login')) {
        window.location.href = '/login';
      }
    }
    return Promise.reject(err);
  }
);

export default api;

export const authApi = {
  register: (data) => api.post('/api/auth/register', data),
  login: (data) => api.post('/api/auth/login', data),
  me: () => api.get('/api/auth/me'),
};

export const resumeApi = {
  list: (page = 0, size = 10) => api.get('/api/resumes', { params: { page, size } }),
  get: (id) => api.get(`/api/resumes/${id}`),
  create: (data) => api.post('/api/resumes', data),
  update: (id, data) => api.put(`/api/resumes/${id}`, data),
  remove: (id) => api.delete(`/api/resumes/${id}`),
  previewPdf: (formData) =>
    api.post('/api/resumes/preview-pdf', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
  uploadPdf: (formData) =>
    api.post('/api/resumes/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
};

export const jobApi = {
  list: (page = 0, size = 10, mine = false) =>
    api.get('/api/jobs', { params: { page, size, mine } }),
  get: (id) => api.get(`/api/jobs/${id}`),
  create: (data) => api.post('/api/jobs', data),
  update: (id, data) => api.put(`/api/jobs/${id}`, data),
  remove: (id) => api.delete(`/api/jobs/${id}`),
  previewPdf: (formData) =>
    api.post('/api/jobs/preview-pdf', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
  uploadPdf: (formData) =>
    api.post('/api/jobs/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    }),
};

export const matchApi = {
  match: (resumeId, jobId) => api.post('/api/match', { resumeId, jobId }),
  recommendJobs: (resumeId, topK = 5) =>
    api.post('/api/match/recommend-jobs', { resumeId, topK }),
  recommendResumes: (jobId, topK = 5) =>
    api.post('/api/match/recommend-resumes', { jobId, topK }),
  history: (page = 0, size = 10) =>
    api.get('/api/match/history', { params: { page, size } }),
  cacheStats: () => api.get('/api/match/cache-stats'),
};

export const searchApi = {
  autocomplete: (q, type = 'SKILL', limit = 10) =>
    api.get('/api/search/autocomplete', { params: { q, type, limit } }),
  search: (params) => api.get('/api/search', { params }),
  history: (page = 0, size = 10) =>
    api.get('/api/search/history', { params: { page, size } }),
};

export const dashboardApi = {
  get: () => api.get('/api/dashboard'),
};

export const skillApi = {
  list: () => api.get('/api/skills'),
  related: (name, depth = 2) =>
    api.get(`/api/skills/${encodeURIComponent(name)}/related`, { params: { depth } }),
};
