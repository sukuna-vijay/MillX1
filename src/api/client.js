import axios from 'axios';

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/millx_api/';
export const MEDIA_BASE_URL = import.meta.env.VITE_MEDIA_BASE_URL || '/millx_api/';

export const TOKEN_KEY = 'millx_auth_token';
export const USER_KEY = 'millx_auth_user';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 20000,
});

apiClient.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY);
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
  }
  return config;
});

/**
 * Resolves a backend image path (relative or absolute LAN URL) into a browser-loadable URL.
 */
export function resolveMediaUrl(path, fallback = '/assets/ic_rice_rate.jpg') {
  if (!path || typeof path !== 'string' || path.trim() === '') {
    return fallback;
  }
  const clean = path.trim();
  if (clean.startsWith('data:') || clean.startsWith('/assets/')) {
    return clean;
  }
  // If backend returned full http://<ip>/millx_api/... rewrite to MEDIA_BASE_URL
  const millxIdx = clean.indexOf('/millx_api/');
  if (millxIdx !== -1) {
    const rel = clean.slice(millxIdx + '/millx_api/'.length);
    return `${MEDIA_BASE_URL}${rel}`;
  }
  if (clean.startsWith('http://') || clean.startsWith('https://')) {
    return clean;
  }
  return `${MEDIA_BASE_URL}${clean.replace(/^\/+/, '')}`;
}

export function getMachineFallbackImage(name = '') {
  const n = name.toLowerCase();
  if (n.includes('chilli')) return '/assets/ic_chilli_machine.jpeg';
  if (n.includes('flour')) return '/assets/ic_flour_machine.webp';
  if (n.includes('idly') || n.includes('idli')) return '/assets/ic_idly_machine.jpg';
  if (n.includes('karuka') || n.includes('bran')) return '/assets/ic_karuka_machine.jpg';
  if (n.includes('wheat')) return '/assets/ic_wheat_machine.jpeg';
  return '/assets/ic_rice_machine.webp';
}

export function getProductFallbackImage(name = '') {
  const n = name.toLowerCase();
  if (n.includes('chilli')) return '/assets/ic_chilli_rate.png';
  if (n.includes('corn')) return '/assets/ic_corn_rate.png';
  if (n.includes('flour')) return '/assets/ic_flour_rate.jpg';
  if (n.includes('idly') || n.includes('idli')) return '/assets/ic_idly_rate.jpg';
  if (n.includes('karuka')) return '/assets/ic_karuka_bran.jpeg';
  if (n.includes('satha')) return '/assets/ic_satha_bran.jpeg';
  if (n.includes('peanut') || n.includes('oil')) return '/assets/ic_peanut_oilcake.jpg';
  if (n.includes('pearl') || n.includes('bajra')) return '/assets/ic_pearl_rate.jpg';
  if (n.includes('ragi')) return '/assets/ic_ragi_rate.jpg';
  if (n.includes('wheat')) return '/assets/ic_wheat_rate.jpg';
  return '/assets/ic_rice_rate.jpg';
}

export default apiClient;
