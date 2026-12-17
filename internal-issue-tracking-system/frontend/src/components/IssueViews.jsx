import {
  STATUS_FLOW,
  STATUS_META,
  formatDateTime,
  formatRelativeTime,
  formatShortId,
  getInitials,
  getNextStatus,
  normalizeStatus,
} from '../constants/issues.js'
import { Icon } from './Icons.jsx'
import { LifecycleStepper, StatusBadge } from './StatusComponents.jsx'

export function EmptyState({ isAdmin, hasFilters, onResetFilters, onCreate }) {
  if (hasFilters) {
    return (
      <div className="empty-state">
        <div className="empty-icon">
          <Icon name="search" size={24} />
        </div>
        <h3>No matching issues</h3>
        <p>Try clearing your search query or switching the status filter.</p>
        <button type="button" className="button button-secondary" onClick={onResetFilters}>
          Clear filters
        </button>
      </div>
    )
  }

  return (
    <div className="empty-state">
      <div className="empty-icon">
        <Icon name="ticket" size={26} />
      </div>
      <h3>No issues reported yet</h3>
      <p>
        {isAdmin
          ? 'Issues raised by employees will appear here in real time for triage and status updates.'
          : 'Raise your first issue to report a problem and track it from Open to Resolved.'}
      </p>
      {!isAdmin && (
        <button type="button" className="button button-primary" onClick={onCreate}>
          <Icon name="plus" size={16} />
          <span>Raise first issue</span>
        </button>
      )}
    </div>
  )
}

export function IssueTable({ issues, isAdmin, updatingId, onSelect, onAdvance }) {
  return (
    <div className="table-wrap">
      <table className="issue-table">
        <thead>
          <tr>
            <th>Issue</th>
            <th>Reporter</th>
            <th>Created</th>
            <th>Status &amp; Lifecycle</th>
            {isAdmin && <th className="col-action">Action</th>}
          </tr>
        </thead>
        <tbody>
          {issues.map((issue) => {
            const status = normalizeStatus(issue.status)
            const nextStatus = getNextStatus(status)
            const isBusy = updatingId === issue.id

            return (
              <tr
                key={issue.id}
                className="issue-row"
                onClick={() => onSelect(issue)}
                tabIndex={0}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' || e.key === ' ') {
                    e.preventDefault()
                    onSelect(issue)
                  }
                }}
              >
                <td>
                  <div className="issue-title-cell">
                    <span className="issue-reference">{formatShortId(issue.id)}</span>
                    <strong>{issue.title}</strong>
                    <small>{issue.description}</small>
                  </div>
                </td>
                <td>
                  <div className="reporter-cell">
                    <span className="mini-avatar">{getInitials(issue.createdByName || issue.createdByEmail)}</span>
                    <div>
                      <strong>{issue.createdByName || 'Employee'}</strong>
                      <small>{issue.createdByEmail}</small>
                    </div>
                  </div>
                </td>
                <td>
                  <div className="date-cell">
                    <strong>{formatRelativeTime(issue.createdAt)}</strong>
                    <small>{formatDateTime(issue.createdAt)}</small>
                  </div>
                </td>
                <td>
                  <div className="status-cell">
                    <StatusBadge status={status} />
                    <LifecycleStepper status={status} compact />
                  </div>
                </td>
                {isAdmin && (
                  <td className="col-action" onClick={(e) => e.stopPropagation()}>
                    {nextStatus ? (
                      <button
                        type="button"
                        className={`action-pill action-${nextStatus.toLowerCase()}`}
                        disabled={isBusy}
                        onClick={() => onAdvance(issue, nextStatus)}
                      >
                        {isBusy ? 'Saving…' : STATUS_META[status].nextActionLabel}
                        {!isBusy && <Icon name="arrow" size={13} />}
                      </button>
                    ) : (
                      <span className="complete-label">
                        <Icon name="checkCircle" size={14} />
                        Completed
                      </span>
                    )}
                  </td>
                )}
              </tr>
            )
          })}
        </tbody>
      </table>
    </div>
  )
}

export function IssueBoard({ issues, isAdmin, updatingId, onSelect, onAdvance }) {
  return (
    <div className="board-grid">
      {STATUS_FLOW.map((colStatus) => {
        const meta = STATUS_META[colStatus]
        const colIssues = issues.filter((i) => normalizeStatus(i.status) === colStatus)

        return (
          <section key={colStatus} className="board-column">
            <header className="board-column-header">
              <StatusBadge status={colStatus} />
              <span className="board-count">{colIssues.length}</span>
            </header>

            <div className="board-cards">
              {colIssues.length === 0 ? (
                <div className="board-empty">No {meta.label.toLowerCase()} issues</div>
              ) : (
                colIssues.map((issue) => {
                  const nextStatus = getNextStatus(colStatus)
                  const isBusy = updatingId === issue.id

                  return (
                    <article
                      key={issue.id}
                      className="board-card"
                      onClick={() => onSelect(issue)}
                      tabIndex={0}
                      onKeyDown={(e) => {
                        if (e.key === 'Enter' || e.key === ' ') {
                          e.preventDefault()
                          onSelect(issue)
                        }
                      }}
                    >
                      <div className="board-card-top">
                        <span className="issue-reference">{formatShortId(issue.id)}</span>
                        <span className="board-time">{formatRelativeTime(issue.createdAt)}</span>
                      </div>
                      <h4>{issue.title}</h4>
                      <p>{issue.description}</p>
                      <div className="board-card-footer">
                        <div className="board-reporter">
                          <span className="mini-avatar">
                            {getInitials(issue.createdByName || issue.createdByEmail)}
                          </span>
                          <span>{issue.createdByName || issue.createdByEmail}</span>
                        </div>
                        {isAdmin && nextStatus && (
                          <button
                            type="button"
                            className={`action-pill action-${nextStatus.toLowerCase()}`}
                            disabled={isBusy}
                            onClick={(e) => {
                              e.stopPropagation()
                              onAdvance(issue, nextStatus)
                            }}
                          >
                            {isBusy ? 'Saving…' : meta.nextActionLabel}
                            {!isBusy && <Icon name="arrow" size={12} />}
                          </button>
                        )}
                      </div>
                    </article>
                  )
                })
              )}
            </div>
          </section>
        )
      })}
    </div>
  )
}
