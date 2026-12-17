import { useCallback, useEffect, useMemo, useState } from 'react'
import { AuthScreen } from './components/AuthScreen.jsx'
import { Icon } from './components/Icons.jsx'
import { IssueDetailModal, RaiseIssueModal } from './components/IssueModal.jsx'
import { EmptyState, IssueBoard, IssueTable } from './components/IssueViews.jsx'
import {
  STATUS_FLOW,
  STATUS_META,
  getInitials,
  normalizeStatus,
} from './constants/issues.js'
import {
  checkHealth,
  createIssue,
  fetchCurrentUser,
  getIssues,
  login,
  readSession,
  register,
  saveSession,
  updateIssueStatus,
} from './services/api.js'
import './App.css'

function StatCard({ label, value, helper, icon, tone, onClick }) {
  return (
    <button type="button" className="stat-card" onClick={onClick}>
      <div className={`stat-icon stat-${tone}`}>
        <Icon name={icon} size={20} />
      </div>
      <div className="stat-copy">
        <span>{label}</span>
        <strong>{value}</strong>
        <small>{helper}</small>
      </div>
    </button>
  )
}

function Dashboard({ session, onLogout, onSessionUserUpdate }) {
  const { user } = session
  const isAdmin = user.role === 'ADMIN'

  const [activeView, setActiveView] = useState('overview')
  const [layoutMode, setLayoutMode] = useState('list')
  const [statusFilter, setStatusFilter] = useState('ALL')
  const [search, setSearch] = useState('')
  const [sortOrder, setSortOrder] = useState('newest')

  const [issues, setIssues] = useState([])
  const [issuesBusy, setIssuesBusy] = useState(true)
  const [issuesError, setIssuesError] = useState('')
  const [updatingId, setUpdatingId] = useState('')

  const [showCreate, setShowCreate] = useState(false)
  const [selectedIssue, setSelectedIssue] = useState(null)
  const [mobileNav, setMobileNav] = useState(false)
  const [apiOnline, setApiOnline] = useState(true)
  const [toast, setToast] = useState(null)

  const notify = useCallback((message, tone = 'success') => {
    const id = Date.now()
    setToast({ id, message, tone })
    window.setTimeout(() => {
      setToast((prev) => (prev?.id === id ? null : prev))
    }, 4000)
  }, [])

  const loadIssues = useCallback(async () => {
    setIssuesBusy(true)
    setIssuesError('')
    try {
      const list = await getIssues()
      setIssues(list)
      setApiOnline(true)
    } catch (err) {
      if (err.status === 401) {
        onLogout(err.message)
        return
      }
      if (err.status === 0) setApiOnline(false)
      setIssuesError(err.message)
    } finally {
      setIssuesBusy(false)
    }
  }, [onLogout])

  useEffect(() => {
    loadIssues()
  }, [loadIssues])

  useEffect(() => {
    let active = true
    fetchCurrentUser(session.token)
      .then((freshUser) => {
        if (active) onSessionUserUpdate(freshUser)
      })
      .catch((err) => {
        if (active && err.status === 401) onLogout(err.message)
      })

    checkHealth()
      .then(() => {
        if (active) setApiOnline(true)
      })
      .catch(() => {
        if (active) setApiOnline(false)
      })

    return () => {
      active = false
    }
  }, [session.token, onLogout, onSessionUserUpdate])

  const counts = useMemo(() => {
    const open = issues.filter((i) => normalizeStatus(i.status) === 'OPEN').length
    const progress = issues.filter((i) => normalizeStatus(i.status) === 'IN_PROGRESS').length
    const resolved = issues.filter((i) => normalizeStatus(i.status) === 'RESOLVED').length
    const total = issues.length
    const resolutionRate = total > 0 ? Math.round((resolved / total) * 100) : 0
    return { total, open, progress, resolved, resolutionRate }
  }, [issues])

  const searchedIssues = useMemo(() => {
    const q = search.trim().toLowerCase()
    const matched = issues.filter((issue) => {
      if (!q) return true
      const status = normalizeStatus(issue.status)
      const haystack = [
        issue.id,
        issue.title,
        issue.description,
        issue.createdByName,
        issue.createdByEmail,
        status,
      ]
        .join(' ')
        .toLowerCase()
      return haystack.includes(q)
    })

    return [...matched].sort((a, b) => {
      const ta = new Date(a.createdAt || 0).getTime()
      const tb = new Date(b.createdAt || 0).getTime()
      return sortOrder === 'oldest' ? ta - tb : tb - ta
    })
  }, [issues, search, sortOrder])

  const filteredIssues = useMemo(() => {
    if (statusFilter === 'ALL') return searchedIssues
    return searchedIssues.filter((issue) => normalizeStatus(issue.status) === statusFilter)
  }, [searchedIssues, statusFilter])

  async function handleCreateIssue(payload) {
    try {
      const created = await createIssue(payload)
      setIssues((prev) => [created, ...prev])
      notify('Issue submitted and saved to database.')
    } catch (err) {
      if (err.status === 401) onLogout(err.message)
      throw err
    }
  }

  async function handleAdvanceStatus(issue, nextStatus) {
    if (!issue?.id || !nextStatus) return null
    setUpdatingId(issue.id)
    setIssuesError('')
    try {
      const updated = await updateIssueStatus(issue.id, nextStatus)
      setIssues((prev) => prev.map((item) => (item.id === updated.id ? updated : item)))
      if (selectedIssue?.id === updated.id) setSelectedIssue(updated)
      notify(`Status updated to ${STATUS_META[nextStatus].label}.`)
      return updated
    } catch (err) {
      if (err.status === 401) {
        onLogout(err.message)
        return null
      }
      setIssuesError(err.message)
      notify(err.message, 'error')
      await loadIssues()
      return null
    } finally {
      setUpdatingId('')
    }
  }

  function jumpToIssues(filter = 'ALL') {
    setStatusFilter(filter)
    setActiveView('issues')
    setMobileNav(false)
  }

  const hasActiveFilters = statusFilter !== 'ALL' || search.trim().length > 0

  return (
    <div className="app-shell">
      {mobileNav && <div className="mobile-backdrop" onClick={() => setMobileNav(false)} />}

      <aside className={`sidebar ${mobileNav ? 'sidebar-open' : ''}`}>
        <div className="sidebar-brand">
          <div className="brand-mark">
            <Icon name="ticket" size={21} />
          </div>
          <span>
            Issue<span className="brand-soft">Desk</span>
          </span>
        </div>

        <div className="workspace-label">WORKSPACE</div>
        <div className="workspace-chip">
          <div className="workspace-avatar">{isAdmin ? 'AD' : 'EM'}</div>
          <div>
            <strong>{isAdmin ? 'Admin Console' : 'Employee Portal'}</strong>
            <small>{isAdmin ? 'All organization issues' : 'Personal issue tracker'}</small>
          </div>
          <span className={`workspace-dot ${apiOnline ? '' : 'dot-offline'}`} />
        </div>

        <div className="nav-caption">NAVIGATION</div>
        <nav className="side-nav" aria-label="Main navigation">
          <button
            type="button"
            className={`nav-item ${activeView === 'overview' ? 'nav-active' : ''}`}
            onClick={() => {
              setActiveView('overview')
              setMobileNav(false)
            }}
          >
            <Icon name="grid" size={18} />
            <span>Overview</span>
          </button>
          <button
            type="button"
            className={`nav-item ${activeView === 'issues' ? 'nav-active' : ''}`}
            onClick={() => jumpToIssues('ALL')}
          >
            <Icon name="ticket" size={18} />
            <span>{isAdmin ? 'All issues' : 'My issues'}</span>
            <span className="nav-count">{counts.total}</span>
          </button>
        </nav>

        {!isAdmin ? (
          <div className="sidebar-quick">
            <div className="quick-icon">
              <Icon name="plus" size={17} />
            </div>
            <strong>Report a blocker</strong>
            <p>Submit an issue directly to the admin queue and follow each step.</p>
            <button
              type="button"
              onClick={() => {
                setShowCreate(true)
                setMobileNav(false)
              }}
            >
              <span>Raise an issue</span>
              <Icon name="arrow" size={14} />
            </button>
          </div>
        ) : (
          <div className="sidebar-quick sidebar-quick-admin">
            <div className="quick-icon">
              <Icon name="shield" size={17} />
            </div>
            <strong>Lifecycle rule</strong>
            <p>Statuses progress strictly from Open → In Progress → Resolved.</p>
          </div>
        )}

        <div className="sidebar-bottom">
          <div className="sidebar-help">
            <span className={`help-dot ${apiOnline ? '' : 'dot-offline'}`} />
            <span>{apiOnline ? 'Backend API online' : 'Backend connection lost'}</span>
          </div>
          <button type="button" className="logout-button" onClick={() => onLogout('')}>
            <Icon name="logout" size={17} />
            <span>Sign out</span>
          </button>
        </div>
      </aside>

      <main className="main-area">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="mobile-menu"
              onClick={() => setMobileNav((prev) => !prev)}
              aria-label="Toggle navigation"
            >
              <Icon name="menu" size={20} />
            </button>
            <div className="breadcrumb">
              Workspace <span>/</span>{' '}
              <strong>{activeView === 'overview' ? 'Overview' : isAdmin ? 'All issues' : 'My issues'}</strong>
            </div>
          </div>

          <div className="topbar-user">
            <span className={`role-pill ${isAdmin ? 'role-admin' : 'role-employee'}`}>
              {isAdmin ? 'Administrator' : 'Employee'}
            </span>
            <div className="avatar">{getInitials(user.name)}</div>
            <div className="topbar-user-copy">
              <strong>{user.name}</strong>
              <small>{user.email}</small>
            </div>
          </div>
        </header>

        <div className="content-area">
          {activeView === 'overview' ? (
            <>
              <div className="page-heading">
                <div>
                  <span className="eyebrow">{isAdmin ? 'ADMINISTRATOR OVERVIEW' : 'EMPLOYEE OVERVIEW'}</span>
                  <h1>
                    Welcome back, {user.name.split(' ')[0]} <span className="wave">✦</span>
                  </h1>
                  <p>
                    {isAdmin
                      ? 'Monitor every reported issue and move active work through the lifecycle.'
                      : 'Create new issues and follow real-time status updates from your team.'}
                  </p>
                </div>
                <div className="heading-actions">
                  <button
                    type="button"
                    className="button button-secondary"
                    onClick={loadIssues}
                    disabled={issuesBusy}
                  >
                    <Icon name="refresh" size={16} />
                    <span>Refresh</span>
                  </button>
                  {!isAdmin && (
                    <button type="button" className="button button-primary" onClick={() => setShowCreate(true)}>
                      <Icon name="plus" size={17} />
                      <span>Raise issue</span>
                    </button>
                  )}
                </div>
              </div>

              <section className="stats-grid">
                <StatCard
                  label="Total issues"
                  value={counts.total}
                  helper={isAdmin ? 'Reported organization-wide' : 'Issues you have submitted'}
                  icon="ticket"
                  tone="blue"
                  onClick={() => jumpToIssues('ALL')}
                />
                <StatCard
                  label="Open"
                  value={counts.open}
                  helper="Waiting to be started"
                  icon="clock"
                  tone="amber"
                  onClick={() => jumpToIssues('OPEN')}
                />
                <StatCard
                  label="In progress"
                  value={counts.progress}
                  helper="Actively being handled"
                  icon="spark"
                  tone="violet"
                  onClick={() => jumpToIssues('IN_PROGRESS')}
                />
                <StatCard
                  label="Resolved"
                  value={counts.resolved}
                  helper={`${counts.resolutionRate}% completion rate`}
                  icon="checkCircle"
                  tone="green"
                  onClick={() => jumpToIssues('RESOLVED')}
                />
              </section>

              {counts.total > 0 && (
                <section className="panel progress-panel">
                  <div className="progress-top">
                    <div>
                      <strong>Resolution pipeline</strong>
                      <small>
                        {counts.resolved} of {counts.total} issues resolved
                      </small>
                    </div>
                    <span className="progress-pct">{counts.resolutionRate}%</span>
                  </div>
                  <div className="progress-bar" role="img" aria-label={`${counts.resolutionRate}% resolved`}>
                    <div
                      className="seg-resolved"
                      style={{ width: `${(counts.resolved / counts.total) * 100}%` }}
                    />
                    <div
                      className="seg-progress"
                      style={{ width: `${(counts.progress / counts.total) * 100}%` }}
                    />
                    <div
                      className="seg-open"
                      style={{ width: `${(counts.open / counts.total) * 100}%` }}
                    />
                  </div>
                  <div className="progress-legend">
                    <span>
                      <i className="leg-dot leg-resolved" /> Resolved ({counts.resolved})
                    </span>
                    <span>
                      <i className="leg-dot leg-progress" /> In Progress ({counts.progress})
                    </span>
                    <span>
                      <i className="leg-dot leg-open" /> Open ({counts.open})
                    </span>
                  </div>
                </section>
              )}

              <section className="panel">
                <div className="panel-heading">
                  <div>
                    <h2>{isAdmin ? 'Recent reported issues' : 'Your recent issues'}</h2>
                    <p>Click any issue to inspect full details and lifecycle progress.</p>
                  </div>
                  <button type="button" className="text-button" onClick={() => jumpToIssues('ALL')}>
                    <span>View all</span>
                    <Icon name="arrow" size={15} />
                  </button>
                </div>

                {issuesError && (
                  <div className="inline-error" role="alert">
                    <Icon name="alert" size={17} />
                    <span>{issuesError}</span>
                    <button type="button" onClick={loadIssues}>
                      Retry
                    </button>
                  </div>
                )}

                {issuesBusy ? (
                  <div className="loading-state">
                    <span className="spinner spinner-blue" />
                    <span>Loading issues from database…</span>
                  </div>
                ) : issues.length > 0 ? (
                  <IssueTable
                    issues={issues.slice(0, 6)}
                    isAdmin={isAdmin}
                    updatingId={updatingId}
                    onSelect={setSelectedIssue}
                    onAdvance={handleAdvanceStatus}
                  />
                ) : (
                  <EmptyState
                    isAdmin={isAdmin}
                    hasFilters={false}
                    onCreate={() => setShowCreate(true)}
                  />
                )}
              </section>
            </>
          ) : (
            <>
              <div className="page-heading">
                <div>
                  <span className="eyebrow">ISSUE MANAGEMENT</span>
                  <h1>{isAdmin ? 'All reported issues' : 'My issues'}</h1>
                  <p>
                    {isAdmin
                      ? 'Filter, inspect, and advance issues through Open → In Progress → Resolved.'
                      : 'Search and track every issue you have submitted.'}
                  </p>
                </div>
                <div className="heading-actions">
                  <div className="view-toggle" role="group" aria-label="Layout mode">
                    <button
                      type="button"
                      className={`view-btn ${layoutMode === 'list' ? 'view-btn-active' : ''}`}
                      onClick={() => setLayoutMode('list')}
                    >
                      <Icon name="list" size={15} />
                      <span>List</span>
                    </button>
                    <button
                      type="button"
                      className={`view-btn ${layoutMode === 'board' ? 'view-btn-active' : ''}`}
                      onClick={() => setLayoutMode('board')}
                    >
                      <Icon name="columns" size={15} />
                      <span>Board</span>
                    </button>
                  </div>
                  <button
                    type="button"
                    className="button button-secondary"
                    onClick={loadIssues}
                    disabled={issuesBusy}
                  >
                    <Icon name="refresh" size={16} />
                    <span>Refresh</span>
                  </button>
                  {!isAdmin && (
                    <button type="button" className="button button-primary" onClick={() => setShowCreate(true)}>
                      <Icon name="plus" size={17} />
                      <span>Raise issue</span>
                    </button>
                  )}
                </div>
              </div>

              <section className="panel">
                <div className="list-toolbar">
                  {layoutMode === 'list' ? (
                    <div className="filter-pills" role="group" aria-label="Filter by status">
                      {[
                        { key: 'ALL', label: 'All', count: counts.total },
                        ...STATUS_FLOW.map((s) => ({
                          key: s,
                          label: STATUS_META[s].label,
                          count: issues.filter((i) => normalizeStatus(i.status) === s).length,
                        })),
                      ].map((tab) => (
                        <button
                          key={tab.key}
                          type="button"
                          className={`filter-pill ${statusFilter === tab.key ? 'filter-pill-active' : ''}`}
                          onClick={() => setStatusFilter(tab.key)}
                        >
                          <span>{tab.label}</span>
                          <span className="pill-count">{tab.count}</span>
                        </button>
                      ))}
                    </div>
                  ) : (
                    <div className="board-hint">
                      <span>Showing all 3 lifecycle stages</span>
                    </div>
                  )}

                  <div className="toolbar-controls">
                    <div className="search-box">
                      <Icon name="search" size={16} />
                      <input
                        value={search}
                        onChange={(e) => setSearch(e.target.value)}
                        placeholder="Search title, description, reporter…"
                        aria-label="Search issues"
                      />
                      {search && (
                        <button
                          type="button"
                          className="clear-search"
                          onClick={() => setSearch('')}
                          aria-label="Clear search"
                        >
                          <Icon name="close" size={13} />
                        </button>
                      )}
                    </div>

                    <select
                      className="sort-select"
                      value={sortOrder}
                      onChange={(e) => setSortOrder(e.target.value)}
                      aria-label="Sort issues"
                    >
                      <option value="newest">Newest first</option>
                      <option value="oldest">Oldest first</option>
                    </select>
                  </div>
                </div>

                {issuesError && (
                  <div className="inline-error" role="alert">
                    <Icon name="alert" size={17} />
                    <span>{issuesError}</span>
                    <button type="button" onClick={loadIssues}>
                      Retry
                    </button>
                  </div>
                )}

                {issuesBusy ? (
                  <div className="loading-state">
                    <span className="spinner spinner-blue" />
                    <span>Loading issues from database…</span>
                  </div>
                ) : layoutMode === 'board' ? (
                  <div className="board-wrap">
                    <IssueBoard
                      issues={searchedIssues}
                      isAdmin={isAdmin}
                      updatingId={updatingId}
                      onSelect={setSelectedIssue}
                      onAdvance={handleAdvanceStatus}
                    />
                  </div>
                ) : filteredIssues.length > 0 ? (
                  <IssueTable
                    issues={filteredIssues}
                    isAdmin={isAdmin}
                    updatingId={updatingId}
                    onSelect={setSelectedIssue}
                    onAdvance={handleAdvanceStatus}
                  />
                ) : (
                  <EmptyState
                    isAdmin={isAdmin}
                    hasFilters={hasActiveFilters}
                    onResetFilters={() => {
                      setStatusFilter('ALL')
                      setSearch('')
                    }}
                    onCreate={() => setShowCreate(true)}
                  />
                )}
              </section>
            </>
          )}
        </div>
      </main>

      {showCreate && (
        <RaiseIssueModal onClose={() => setShowCreate(false)} onCreate={handleCreateIssue} />
      )}

      {selectedIssue && (
        <IssueDetailModal
          issue={selectedIssue}
          isAdmin={isAdmin}
          updatingId={updatingId}
          onClose={() => setSelectedIssue(null)}
          onAdvance={handleAdvanceStatus}
        />
      )}

      {toast && (
        <div className={`toast toast-${toast.tone}`} role="status">
          <Icon name={toast.tone === 'error' ? 'alert' : 'checkCircle'} size={17} />
          <span>{toast.message}</span>
        </div>
      )}
    </div>
  )
}

export default function App() {
  const [session, setSession] = useState(() => readSession())
  const [authMode, setAuthMode] = useState('login')
  const [authBusy, setAuthBusy] = useState(false)
  const [authError, setAuthError] = useState('')

  const handleLogout = useCallback((reason = '') => {
    saveSession(null)
    setSession(null)
    setAuthError(reason || '')
  }, [])

  const handleSessionUserUpdate = useCallback((freshUser) => {
    setSession((prev) => (prev ? { ...prev, user: freshUser } : prev))
  }, [])

  async function handleLogin(credentials) {
    setAuthBusy(true)
    setAuthError('')
    try {
      const nextSession = await login(credentials)
      setSession(nextSession)
    } catch (err) {
      setAuthError(err.message)
    } finally {
      setAuthBusy(false)
    }
  }

  async function handleRegister(details) {
    setAuthBusy(true)
    setAuthError('')
    try {
      const nextSession = await register(details)
      if (nextSession) {
        setSession(nextSession)
      } else {
        setAuthMode('login')
      }
    } catch (err) {
      setAuthError(err.message)
    } finally {
      setAuthBusy(false)
    }
  }

  if (!session) {
    return (
      <AuthScreen
        mode={authMode}
        setMode={(next) => {
          setAuthMode(next)
          setAuthError('')
        }}
        onLogin={handleLogin}
        onRegister={handleRegister}
        busy={authBusy}
        error={authError}
      />
    )
  }

  return (
    <Dashboard
      session={session}
      onLogout={handleLogout}
      onSessionUserUpdate={handleSessionUserUpdate}
    />
  )
}
