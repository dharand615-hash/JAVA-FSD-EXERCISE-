const API_BASE_URL = (
  import.meta.env.VITE_API_BASE_URL ||
  import.meta.env.VITE_API_URL ||
  'http://localhost:8080'
).replace(/\/+$/, '')

const SESSION_KEY = 'issuedesk_session'

export function getApiBaseUrl() {
  return API_BASE_URL
}

export function readSession() {
  try {
    const raw = localStorage.getItem(SESSION_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    if (!parsed?.token) return null
    return parsed
  } catch {
    return null
  }
}

export function saveSession(session) {
  if (session?.token) {
    localStorage.setItem(SESSION_KEY, JSON.stringify(session))
  } else {
    localStorage.removeItem(SESSION_KEY)
  }
}

function decodeJwt(token) {
  try {
    const part = token.split('.')[1]
    if (!part) return {}
    const normalized = part.replace(/-/g, '+').replace(/_/g, '/')
    const decoded = decodeURIComponent(
      Array.from(atob(normalized), (char) => `%${char.charCodeAt(0).toString(16).padStart(2, '0')}`).join('')
    )
    return JSON.parse(decoded)
  } catch {
    return {}
  }
}

function normalizeUser(payload, token, fallback = {}) {
  const claims = token ? decodeJwt(token) : {}
  const source = payload?.user || payload || {}
  const rawRole = String(source?.role || claims?.role || '').toUpperCase()
  const role = rawRole.includes('ADMIN') ? 'ADMIN' : 'EMPLOYEE'

  return {
    id: source?.id || claims?.userId || claims?.id || '',
    name:
      source?.name ||
      claims?.name ||
      fallback.name ||
      (source?.email || claims?.sub || fallback.email || 'User').split('@')[0],
    email: source?.email || claims?.email || claims?.sub || fallback.email || '',
    role,
  }
}

async function request(path, { method = 'GET', body, token } = {}) {
  const activeToken = token !== undefined ? token : readSession()?.token
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (activeToken) headers['Authorization'] = `Bearer ${activeToken}`

  let response
  try {
    response = await fetch(`${API_BASE_URL}${path}`, {
      method,
      headers,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    })
  } catch {
    const err = new Error(`Cannot reach backend at ${API_BASE_URL}. Make sure the Spring Boot server is running.`)
    err.status = 0
    throw err
  }

  const text = await response.text()
  let data = null
  if (text) {
    try {
      data = JSON.parse(text)
    } catch {
      data = text
    }
  }

  if (!response.ok) {
    const message =
      (typeof data === 'string' && data) ||
      data?.message ||
      data?.error ||
      data?.detail ||
      (response.status === 401
        ? 'Your session has expired or credentials are invalid. Please sign in again.'
        : response.status === 403
          ? 'You do not have permission to perform this action.'
          : `Request failed (${response.status})`)

    const err = new Error(message)
    err.status = response.status
    err.payload = data
    throw err
  }

  return data
}

export async function checkHealth() {
  return request('/api/health', { token: '' })
}

export async function login({ email, password }) {
  const payload = await request('/api/auth/login', {
    method: 'POST',
    token: '',
    body: { email, password },
  })
  const token = payload?.token
  if (!token) {
    throw new Error('Authentication succeeded, but no JWT token was returned by the server.')
  }
  const session = { token, user: normalizeUser(payload, token, { email }) }
  saveSession(session)
  return session
}

export async function register({ name, email, password }) {
  const payload = await request('/api/auth/register', {
    method: 'POST',
    token: '',
    body: { name, email, password },
  })
  const token = payload?.token
  if (token) {
    const session = { token, user: normalizeUser(payload, token, { name, email }) }
    saveSession(session)
    return session
  }
  return null
}

export async function fetchCurrentUser(token) {
  const payload = await request('/api/auth/me', { method: 'GET', token })
  const user = normalizeUser(payload, token)
  saveSession({ token, user })
  return user
}

export async function getIssues() {
  const data = await request('/api/issues', { method: 'GET' })
  return Array.isArray(data) ? data : []
}

export async function getIssueById(id) {
  return request(`/api/issues/${encodeURIComponent(id)}`, { method: 'GET' })
}

export async function createIssue({ title, description }) {
  return request('/api/issues', {
    method: 'POST',
    body: { title, description },
  })
}

export async function updateIssueStatus(id, status) {
  return request(`/api/issues/${encodeURIComponent(id)}/status`, {
    method: 'PATCH',
    body: { status },
  })
}
