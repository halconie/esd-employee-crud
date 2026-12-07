// Thin wrapper around fetch. The session cookie travels automatically (same origin);
// for writes we copy Spring's XSRF-TOKEN cookie into the X-XSRF-TOKEN header.

export class ApiError extends Error {
  constructor(status, body) {
    super(body?.detail || defaultMessage(status))
    this.status = status
    this.fieldErrors = body?.fieldErrors || body?.properties?.fieldErrors || {}
  }
}

function defaultMessage(status) {
  if (status === 401) return 'Your session has ended. Reload the page to sign in again.'
  if (status === 403) return 'You don’t have permission to do this.'
  return `The server returned an error (${status}).`
}

export function messageOf(err) {
  if (err instanceof ApiError) return err.message
  return 'Can’t reach the server. Check that the Spring Boot backend is running on port 8080.'
}

function csrfToken() {
  const match = document.cookie.match(/(?:^|;\s*)XSRF-TOKEN=([^;]+)/)
  return match ? decodeURIComponent(match[1]) : null
}

async function request(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json' }
  if (method !== 'GET') {
    const token = csrfToken()
    if (token) headers['X-XSRF-TOKEN'] = token
  }
  const res = await fetch(`/api${path}`, { method, headers, body, credentials: 'same-origin' })
  if (res.status === 204) return null
  const data = await res.json().catch(() => null)
  if (!res.ok) throw new ApiError(res.status, data)
  return data
}

// Employee data goes as a JSON part named "data"; the image as a file part named "photo".
function asMultipart(data, photo) {
  const form = new FormData()
  form.append('data', new Blob([JSON.stringify(data)], { type: 'application/json' }))
  if (photo) form.append('photo', photo)
  return form
}

export const api = {
  me: () => request('/me'),
  logout: () => request('/logout', { method: 'POST' }),
  listDepartments: () => request('/departments'),
  listEmployees: (q) => request('/employees' + (q ? `?q=${encodeURIComponent(q)}` : '')),
  getEmployee: (id) => request(`/employees/${encodeURIComponent(id)}`),
  createEmployee: (data, photo) =>
    request('/employees', { method: 'POST', body: asMultipart(data, photo) }),
  updateEmployee: (id, data, photo) =>
    request(`/employees/${encodeURIComponent(id)}`, { method: 'PUT', body: asMultipart(data, photo) }),
  deleteEmployee: (id) => request(`/employees/${encodeURIComponent(id)}`, { method: 'DELETE' }),
}
