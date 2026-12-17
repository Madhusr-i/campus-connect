/**
 * CampusConnect – Fetch-based HTTP client
 * Depends on: config.js (CONFIG.API_BASE), auth.js (getToken via localStorage)
 */

/** Read JWT from localStorage */
function getToken() {
  return localStorage.getItem('cc_token');
}

/** Build auth + JSON headers */
function authHeaders() {
  return {
    'Authorization': 'Bearer ' + (getToken() || ''),
    'Content-Type': 'application/json'
  };
}

/** Core request helper */
async function _request(method, path, body, extraHeaders) {
  const url = CONFIG.API_BASE + path;
  const options = {
    method,
    headers: { ...authHeaders(), ...extraHeaders }
  };
  if (body !== undefined && body !== null) {
    options.body = JSON.stringify(body);
  }

  let response;
  try {
    response = await fetch(url, options);
  } catch (err) {
    throw new Error('Network error: ' + (err.message || 'Unable to reach server'));
  }

  if (response.ok) {
    // Try to parse JSON; if the body is empty return null
    const text = await response.text();
    if (!text) return null;
    try {
      const parsed = JSON.parse(text);
      if (parsed && typeof parsed === 'object' && 'success' in parsed && 'data' in parsed) {
        return (parsed.data !== null && parsed.data !== undefined) ? parsed.data : parsed;
      }
      return parsed;
    } catch { return text; }
  }

  // Non-2xx: attempt to extract error message from JSON body
  let errMsg = `Request failed with status ${response.status}`;
  try {
    const errBody = await response.json();
    errMsg = errBody.message || errBody.error || errMsg;
    if (errBody.data && typeof errBody.data === 'object' && !Array.isArray(errBody.data)) {
      const details = Object.values(errBody.data).join('; ');
      if (details) errMsg = details;
    }
  } catch { /* ignore parse failure */ }

  const err = new Error(errMsg);
  err.status = response.status;
  throw err;
}

/** Public API client */
const api = {
  get(path) {
    return _request('GET', path, null);
  },

  post(path, body) {
    return _request('POST', path, body);
  },

  put(path, body) {
    return _request('PUT', path, body);
  },

  patch(path, body) {
    return _request('PATCH', path, body);
  },

  del(path) {
    return _request('DELETE', path, null);
  },

  /**
   * Multipart file upload – omits Content-Type so the browser sets the
   * multipart boundary automatically.
   * @param {string} path
   * @param {FormData} formData
   */
  async upload(path, formData) {
    const url = CONFIG.API_BASE + path;
    const token = getToken();
    const headers = {};
    if (token) headers['Authorization'] = 'Bearer ' + token;
    // Do NOT set Content-Type here; browser sets it with the boundary

    let response;
    try {
      response = await fetch(url, { method: 'POST', headers, body: formData });
    } catch (err) {
      throw new Error('Network error: ' + (err.message || 'Unable to reach server'));
    }

    if (response.ok) {
      const text = await response.text();
      if (!text) return null;
      try {
        const parsed = JSON.parse(text);
        if (parsed && typeof parsed === 'object' && 'success' in parsed && 'data' in parsed) {
          return (parsed.data !== null && parsed.data !== undefined) ? parsed.data : parsed;
        }
        return parsed;
      } catch { return text; }
    }

    let errMsg = `Upload failed with status ${response.status}`;
    try {
      const errBody = await response.json();
      errMsg = errBody.message || errBody.error || errMsg;
    } catch { /* ignore */ }
    const err = new Error(errMsg);
    err.status = response.status;
    throw err;
  },

  /**
   * Download a file as a Blob.
   * @param {string} path
   * @returns {Promise<Blob>}
   */
  async download(path) {
    const url = CONFIG.API_BASE + path;
    const token = getToken();
    const headers = {};
    if (token) headers['Authorization'] = 'Bearer ' + token;

    let response;
    try {
      response = await fetch(url, { method: 'GET', headers });
    } catch (err) {
      throw new Error('Network error: ' + (err.message || 'Unable to reach server'));
    }

    if (response.ok) {
      return response.blob();
    }

    let errMsg = `Download failed with status ${response.status}`;
    try {
      const errBody = await response.json();
      errMsg = errBody.message || errBody.error || errMsg;
    } catch { /* ignore */ }
    const err = new Error(errMsg);
    err.status = response.status;
    throw err;
  }
};
