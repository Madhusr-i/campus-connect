/**
 * CampusConnect – Auth helpers
 * Manages JWT + user data in localStorage and handles role-based routing.
 */

const AUTH_TOKEN_KEY = 'cc_token';
const AUTH_USER_KEY  = 'cc_user';

function pageUrl(pathFromFrontendRoot) {
  const prefix = window.location.pathname.startsWith('/frontend/') ? '/frontend' : '';
  return prefix + pathFromFrontendRoot;
}

/**
 * Persist auth credentials to localStorage.
 * @param {string} token  JWT access token
 * @param {Object} user   User object from the API (id, role, username, …)
 */
function saveAuth(token, user) {
  localStorage.setItem(AUTH_TOKEN_KEY, token);
  localStorage.setItem(AUTH_USER_KEY, JSON.stringify(user));
}

/**
 * Retrieve the currently logged-in user object.
 * @returns {Object|null}
 */
function getUser() {
  const raw = localStorage.getItem(AUTH_USER_KEY);
  if (!raw) return null;
  try { return JSON.parse(raw); } catch { return null; }
}

/**
 * Clear all auth data and redirect to the login page.
 */
function logout() {
  localStorage.removeItem(AUTH_TOKEN_KEY);
  localStorage.removeItem(AUTH_USER_KEY);
  window.location.href = pageUrl('/pages/login.html');
}

/**
 * Guard a page: redirect to login if no token is present.
 * Optionally enforce a specific role.
 *
 * @param {string|null} role  Expected role string, e.g. 'STUDENT', 'COMPANY', 'ADMIN'
 */
function requireAuth(role) {
  const token = localStorage.getItem(AUTH_TOKEN_KEY);
  if (!token) {
    window.location.href = pageUrl('/pages/login.html');
    return;
  }
  if (role) {
    const user = getUser();
    if (!user || user.role !== role) {
      // Wrong role – redirect to their own dashboard or login
      if (user && user.role) {
        redirectByRole(user.role);
      } else {
        window.location.href = pageUrl('/pages/login.html');
      }
    }
  }
}

/**
 * Redirect a user to their role-specific dashboard.
 * @param {string} role  'STUDENT' | 'COMPANY' | 'ADMIN'
 */
function redirectByRole(role) {
  switch (role) {
    case 'STUDENT':
      window.location.href = pageUrl('/pages/student/dashboard.html');
      break;
    case 'COMPANY':
      window.location.href = pageUrl('/pages/company/dashboard.html');
      break;
    case 'ADMIN':
      window.location.href = pageUrl('/pages/admin/dashboard.html');
      break;
    default:
      window.location.href = pageUrl('/pages/login.html');
  }
}

/* ── Toast helper (depends on main.css .cc-toast-* classes) ── */
(function () {
  let container = null;

  function getContainer() {
    if (!container) {
      container = document.createElement('div');
      container.className = 'cc-toast-container';
      document.body.appendChild(container);
    }
    return container;
  }

  const ICONS = {
    success: 'fa-circle-check',
    error:   'fa-circle-xmark',
    warning: 'fa-triangle-exclamation',
    info:    'fa-circle-info'
  };

  /**
   * Show a toast notification.
   * @param {string} type    'success'|'error'|'warning'|'info'
   * @param {string} title   Bold title line
   * @param {string} message Body text
   * @param {number} [ms]    Auto-dismiss after ms (default 4000)
   */
  window.showToast = function (type, title, message, ms = 4000) {
    const c = getContainer();
    const icon = ICONS[type] || 'fa-bell';

    const el = document.createElement('div');
    el.className = `cc-toast toast-${type}`;
    el.innerHTML = `
      <div class="toast-icon"><i class="fa-solid ${icon}"></i></div>
      <div class="toast-body">
        <div class="toast-title">${title}</div>
        ${message ? `<div class="toast-msg">${message}</div>` : ''}
      </div>
      <button type="button" class="btn-close btn-close-sm ms-auto" aria-label="Close"></button>
    `;

    c.appendChild(el);

    el.querySelector('.btn-close').addEventListener('click', () => dismiss(el));

    if (ms > 0) {
      setTimeout(() => dismiss(el), ms);
    }
  };

  function dismiss(el) {
    el.classList.add('hiding');
    el.addEventListener('transitionend', () => el.remove(), { once: true });
  }
})();
