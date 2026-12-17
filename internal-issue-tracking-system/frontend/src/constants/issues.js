export const STATUS_FLOW = ['OPEN', 'IN_PROGRESS', 'RESOLVED']

export const STATUS_META = {
  OPEN: {
    key: 'OPEN',
    label: 'Open',
    shortLabel: 'Open',
    description: 'Submitted and waiting for admin review',
    nextStatus: 'IN_PROGRESS',
    nextActionLabel: 'Start progress',
  },
  IN_PROGRESS: {
    key: 'IN_PROGRESS',
    label: 'In Progress',
    shortLabel: 'In Progress',
    description: 'Actively being investigated and handled',
    nextStatus: 'RESOLVED',
    nextActionLabel: 'Mark resolved',
  },
  RESOLVED: {
    key: 'RESOLVED',
    label: 'Resolved',
    shortLabel: 'Resolved',
    description: 'Completed and closed',
    nextStatus: null,
    nextActionLabel: null,
  },
}

export function normalizeStatus(status) {
  const upper = String(status || 'OPEN').toUpperCase()
  return STATUS_FLOW.includes(upper) ? upper : 'OPEN'
}

export function getNextStatus(status) {
  const normalized = normalizeStatus(status)
  return STATUS_META[normalized]?.nextStatus || null
}

export function formatShortId(id) {
  if (!id) return 'ISS-NEW'
  const str = String(id)
  return `ISS-${str.slice(-6).toUpperCase()}`
}

export function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  return new Intl.DateTimeFormat('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(date)
}

export function formatRelativeTime(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const diffSeconds = Math.floor((Date.now() - date.getTime()) / 1000)
  if (diffSeconds < 60) return 'Just now'
  const diffMinutes = Math.floor(diffSeconds / 60)
  if (diffMinutes < 60) return `${diffMinutes}m ago`
  const diffHours = Math.floor(diffMinutes / 60)
  if (diffHours < 24) return `${diffHours}h ago`
  const diffDays = Math.floor(diffHours / 24)
  if (diffDays < 7) return `${diffDays}d ago`
  return new Intl.DateTimeFormat('en-IN', {
    day: '2-digit',
    month: 'short',
    year: 'numeric',
  }).format(date)
}

export function getInitials(name = 'User') {
  return (
    name
      .trim()
      .split(/\s+/)
      .slice(0, 2)
      .map((part) => part[0]?.toUpperCase())
      .join('') || 'U'
  )
}
