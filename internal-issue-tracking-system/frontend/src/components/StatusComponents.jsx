import { STATUS_FLOW, STATUS_META, normalizeStatus } from '../constants/issues.js'
import { Icon } from './Icons.jsx'

export function StatusBadge({ status }) {
  const normalized = normalizeStatus(status)
  const meta = STATUS_META[normalized]
  return (
    <span className={`status-badge status-${normalized.toLowerCase()}`}>
      <span className="status-dot" />
      {meta.label}
    </span>
  )
}

export function LifecycleStepper({ status, compact = false }) {
  const normalized = normalizeStatus(status)
  const currentIndex = STATUS_FLOW.indexOf(normalized)

  if (compact) {
    return (
      <div className="stepper-compact" aria-label={`Status: ${STATUS_META[normalized].label}`}>
        {STATUS_FLOW.map((step, idx) => {
          const state = idx < currentIndex ? 'done' : idx === currentIndex ? 'current' : 'upcoming'
          return (
            <div key={step} className={`stepper-compact-seg stepper-${state}`} title={STATUS_META[step].label} />
          )
        })}
      </div>
    )
  }

  return (
    <ol className="lifecycle-stepper" aria-label="Issue lifecycle progress">
      {STATUS_FLOW.map((step, idx) => {
        const isDone = idx < currentIndex || (idx === currentIndex && normalized === 'RESOLVED')
        const isCurrent = idx === currentIndex && normalized !== 'RESOLVED'
        const meta = STATUS_META[step]

        return (
          <li
            key={step}
            className={`step-item ${isDone ? 'step-done' : ''} ${isCurrent ? 'step-current' : ''}`}
            aria-current={idx === currentIndex ? 'step' : undefined}
          >
            <div className="step-node">
              {isDone ? <Icon name="check" size={13} /> : <span>{idx + 1}</span>}
            </div>
            <div className="step-text">
              <strong>{meta.label}</strong>
              <small>{meta.description}</small>
            </div>
          </li>
        )
      })}
    </ol>
  )
}
