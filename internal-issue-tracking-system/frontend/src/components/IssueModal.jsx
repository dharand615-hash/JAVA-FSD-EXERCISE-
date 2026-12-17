import { useEffect, useState } from 'react'
import {
  STATUS_META,
  formatDateTime,
  formatShortId,
  getNextStatus,
  normalizeStatus,
} from '../constants/issues.js'
import { getIssueById } from '../services/api.js'
import { Icon } from './Icons.jsx'
import { LifecycleStepper, StatusBadge } from './StatusComponents.jsx'

export function RaiseIssueModal({ onClose, onCreate }) {
  const [title, setTitle] = useState('')
  const [description, setDescription] = useState('')
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')

  useEffect(() => {
    function onKeyDown(e) {
      if (e.key === 'Escape' && !busy) onClose()
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [busy, onClose])

  async function handleSubmit(e) {
    e.preventDefault()
    if (!title.trim() || !description.trim()) return
    setError('')
    setBusy(true)
    try {
      await onCreate({ title: title.trim(), description: description.trim() })
      onClose()
    } catch (err) {
      setError(err.message)
      setBusy(false)
    }
  }

  return (
    <div
      className="modal-backdrop"
      role="presentation"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget && !busy) onClose()
      }}
    >
      <section className="modal-card" role="dialog" aria-modal="true" aria-labelledby="raise-issue-title">
        <div className="modal-heading">
          <div>
            <span className="eyebrow">NEW ISSUE REQUEST</span>
            <h2 id="raise-issue-title">Raise an issue</h2>
            <p>Provide clear details. New issues start in Open status for admin triage.</p>
          </div>
          <button
            type="button"
            className="icon-button"
            onClick={onClose}
            disabled={busy}
            aria-label="Close modal"
          >
            <Icon name="close" size={17} />
          </button>
        </div>

        {error && (
          <div className="alert alert-error" role="alert">
            <Icon name="alert" size={17} />
            <span>{error}</span>
          </div>
        )}

        <form className="issue-form" onSubmit={handleSubmit}>
          <label>
            <div className="label-row">
              <span>Issue title</span>
              <span className="char-count">{title.length}/120</span>
            </div>
            <input
              value={title}
              onChange={(e) => setTitle(e.target.value)}
              placeholder="e.g., Unable to access internal payroll portal"
              required
              maxLength={120}
              autoFocus
            />
          </label>

          <label>
            <div className="label-row">
              <span>Description</span>
              <span className="char-count">{description.length}/5000</span>
            </div>
            <textarea
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Describe what happened, steps to reproduce, and impact…"
              required
              maxLength={5000}
              rows={6}
            />
          </label>

          <div className="form-footer">
            <span className="form-note">
              <Icon name="clock" size={14} /> Initial status: <strong>Open</strong>
            </span>
            <div className="form-actions">
              <button type="button" className="button button-secondary" onClick={onClose} disabled={busy}>
                Cancel
              </button>
              <button
                type="submit"
                className="button button-primary"
                disabled={busy || !title.trim() || !description.trim()}
              >
                {busy && <span className="spinner" />}
                <span>{busy ? 'Submitting…' : 'Submit issue'}</span>
                {!busy && <Icon name="arrow" size={15} />}
              </button>
            </div>
          </div>
        </form>
      </section>
    </div>
  )
}

export function IssueDetailModal({ issue, isAdmin, onClose, onAdvance, updatingId }) {
  const [detail, setDetail] = useState(issue)
  const [loadingDetail, setLoadingDetail] = useState(false)

  useEffect(() => {
    setDetail(issue)
    if (!issue?.id) return
    let active = true
    setLoadingDetail(true)
    getIssueById(issue.id)
      .then((fresh) => {
        if (active && fresh) setDetail(fresh)
      })
      .catch(() => {
        // Keep the list snapshot if detail fetch fails silently
      })
      .finally(() => {
        if (active) setLoadingDetail(false)
      })
    return () => {
      active = false
    }
  }, [issue])

  useEffect(() => {
    function onKeyDown(e) {
      if (e.key === 'Escape') onClose()
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [onClose])

  if (!detail) return null

  const status = normalizeStatus(detail.status)
  const nextStatus = getNextStatus(status)
  const isBusy = updatingId === detail.id

  return (
    <div
      className="modal-backdrop"
      role="presentation"
      onMouseDown={(e) => {
        if (e.target === e.currentTarget) onClose()
      }}
    >
      <section className="modal-card modal-card-wide" role="dialog" aria-modal="true" aria-labelledby="detail-title">
        <div className="modal-heading">
          <div className="detail-head-meta">
            <div className="detail-badges">
              <span className="issue-ref-pill">{formatShortId(detail.id)}</span>
              <StatusBadge status={status} />
              {loadingDetail && <span className="sync-pill">Syncing…</span>}
            </div>
            <h2 id="detail-title">{detail.title}</h2>
          </div>
          <button type="button" className="icon-button" onClick={onClose} aria-label="Close detail">
            <Icon name="close" size={17} />
          </button>
        </div>

        <div className="detail-section">
          <div className="detail-section-label">LIFECYCLE PROGRESS</div>
          <LifecycleStepper status={status} />
        </div>

        <div className="detail-section">
          <div className="detail-section-label">DESCRIPTION</div>
          <div className="detail-description">{detail.description}</div>
        </div>

        <div className="detail-meta-grid">
          <div className="meta-item">
            <span>Submitted by</span>
            <strong>{detail.createdByName || 'Employee'}</strong>
            <small>{detail.createdByEmail}</small>
          </div>
          <div className="meta-item">
            <span>Created</span>
            <strong>{formatDateTime(detail.createdAt)}</strong>
          </div>
          <div className="meta-item">
            <span>Last updated</span>
            <strong>{formatDateTime(detail.updatedAt)}</strong>
          </div>
          <div className="meta-item">
            <span>Database ID</span>
            <strong className="mono-id">{detail.id}</strong>
          </div>
        </div>

        <div className="detail-footer">
          <p className="rule-hint">
            <Icon name="shield" size={14} />
            <span>Transitions follow Open → In Progress → Resolved only (no skipping or reverting).</span>
          </p>
          <div className="form-actions">
            <button type="button" className="button button-secondary" onClick={onClose}>
              Close
            </button>
            {isAdmin && nextStatus && (
              <button
                type="button"
                className="button button-primary"
                disabled={isBusy}
                onClick={async () => {
                  const updated = await onAdvance(detail, nextStatus)
                  if (updated) setDetail(updated)
                }}
              >
                {isBusy && <span className="spinner" />}
                <span>{isBusy ? 'Updating…' : STATUS_META[status].nextActionLabel}</span>
                {!isBusy && <Icon name="arrow" size={15} />}
              </button>
            )}
          </div>
        </div>
      </section>
    </div>
  )
}
