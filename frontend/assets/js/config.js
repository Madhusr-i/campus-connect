/**
 * CampusConnect – Runtime Configuration
 * Single source of truth for the API base URL.
 *
 * To override in production, inject window.__CAMPUSCONNECT_ENV__
 * before this script loads, e.g.:
 *   <script>window.__CAMPUSCONNECT_ENV__ = { API_BASE_URL: 'https://api.example.com' };</script>
 */
const CONFIG = {
  API_BASE: (window.__CAMPUSCONNECT_ENV__ && window.__CAMPUSCONNECT_ENV__.API_BASE_URL) || 'http://localhost:8080'
};
