import axios from 'axios';

const API_BASE_URL = 'http://localhost:8080';

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

// Request interceptor to attach JWT token and user identification headers
apiClient.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('bb_token');
    if (token) {
      config.headers['Authorization'] = `Bearer ${token}`;
    }
    const userJson = localStorage.getItem('bb_user');
    if (userJson) {
      try {
        const user = JSON.parse(userJson);
        if (user && user.id) {
          config.headers['X-User-Id'] = String(user.id);
        }
        if (user && user.email) {
          config.headers['X-User-Email'] = user.email;
        }
        if (user && user.role) {
          config.headers['X-User-Role'] = user.role;
        }
        if (user && (user.fullName || user.name)) {
          config.headers['X-User-Name'] = user.fullName || user.name;
        }
      } catch (e) {
        // ignore parse error
      }
    }
    return config;
  },
  (error) => Promise.reject(error)
);

// Response interceptor to catch unauthorized or errors
apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error.response && error.response.status === 401) {
      console.warn('Unauthorized or token expired.');
    }
    return Promise.reject(error);
  }
);

// API Methods
export const api = {
  // Auth
  login: (email, password) => apiClient.post('/api/auth/login', { email, password }),
  register: (data) => apiClient.post('/api/auth/register', data),
  getMe: () => apiClient.get('/api/users/me'),

  // Catalog & Windows
  getCatalog: (category) => apiClient.get('/api/catalog', { params: { category } }),
  createCatalogItem: (data) => apiClient.post('/api/catalog', data),
  getWindows: () => apiClient.get('/api/windows'),
  getWindow: (windowId) => apiClient.get(`/api/windows/${windowId}`),
  createWindow: (data) => apiClient.post('/api/windows', data),
  aggregateWindow: (windowId) => apiClient.post(`/api/windows/${windowId}/aggregate`),
  getManifest: (windowId) => apiClient.get(`/api/windows/${windowId}/manifest`),
  getProratedShares: (windowId) => apiClient.get(`/api/windows/${windowId}/prorated-shares`),

  // Orders / Basket
  updateBasketItem: (windowId, catalogItemId, quantity) =>
    apiClient.post('/api/orders/basket', { windowId, catalogItemId, quantity }),
  getMyBasket: (windowId) => apiClient.get(`/api/orders/basket/${windowId}`),
  getWindowAllOrders: (windowId) => apiClient.get(`/api/orders/window/${windowId}/all`),

  // Negotiation
  getNegotiationState: (windowId) => apiClient.get(`/api/negotiations/${windowId}`),
  submitQuote: (windowId, vendorPrice) => apiClient.post(`/api/negotiations/${windowId}/quote`, { vendorPrice }),
  respondCounterOffer: (windowId, action) => apiClient.post(`/api/negotiations/${windowId}/respond`, { action }),
  adminFinalize: (windowId, finalPrice) => apiClient.post(`/api/negotiations/${windowId}/admin-finalize`, { finalPrice }),

  // Fulfillment & Payment
  getDelivery: (windowId) => apiClient.get(`/api/fulfillment/${windowId}`),
  updateDeliveryStatus: (windowId, status, deliveryNotes) =>
    apiClient.patch(`/api/fulfillment/${windowId}/delivery-status`, { status, deliveryNotes }),
  getWindowInvoices: (windowId) => apiClient.get(`/api/payments/window/${windowId}`),
  getMyInvoices: () => apiClient.get('/api/payments/my-invoices'),
  payInvoice: (invoiceId) => apiClient.post(`/api/payments/${invoiceId}/pay`),
};
