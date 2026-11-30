import React, { useState } from 'react'
import { toast } from 'react-toastify'
import { FiRefreshCw, FiShield } from 'react-icons/fi'
import { BookingStatusBadge, CardsSkeleton, ErrorState } from '@components/feedback/FeedbackStates'
import { useAdminUsers } from 'src/queries/useLogout'
import { useUpdateUserStatus } from 'src/queries/useProfile'
import { useAdminBookings } from 'src/queries/useBookings'
import { venueService } from 'src/services/venueService'
import type { UserStatus } from 'src/types/api'
import { getErrorMessage } from '@utils/ApiClient'
import '../provider/provider.scss'

const AdminDashboard: React.FC = () => {
  const [syncingElastic, setSyncingElastic] = useState(false)
  const { data: usersPage, isLoading: loadingUsers, error: usersErr, refetch: refetchUsers } = useAdminUsers(0, 20, true)
  const { data: bookingsPage, isLoading: loadingBookings } = useAdminBookings(0, 20, true)
  const { mutate: updateStatus } = useUpdateUserStatus()

  const handleStatusChange = (userId: string, nextStatus: UserStatus) => {
    updateStatus(
      { userId, status: nextStatus },
      {
        onSuccess: () => toast.success(`User status updated to ${nextStatus}`),
        onError: (err) => toast.error(getErrorMessage(err)),
      }
    )
  }

  const handleElasticSync = async () => {
    setSyncingElastic(true)
    try {
      await venueService.syncElasticIndex()
      toast.success('Elasticsearch catalog synced from MongoDB')
    } catch (err) {
      toast.error(getErrorMessage(err))
    } finally {
      setSyncingElastic(false)
    }
  }

  return (
    <div className="kv-container kv-provider-page">
      <div className="kv-bookings-page__header" style={{ display: 'flex', justifyContent: 'space-between', flexWrap: 'wrap', gap: 16 }}>
        <div className="kv-provider-page__head">
          <span className="kv-badge kv-badge--gold">
            <FiShield size={13} /> Platform Administration
          </span>
          <h1>Admin Operations Console</h1>
          <p>Manage user accounts, monitor reservations, and trigger catalog re-indexing.</p>
        </div>
        <button
          type="button"
          className="kv-btn kv-btn--outline"
          onClick={handleElasticSync}
          disabled={syncingElastic}
        >
          <FiRefreshCw size={15} /> {syncingElastic ? 'Syncing Index...' : 'Sync Search Index'}
        </button>
      </div>

      <section className="kv-card" style={{ padding: 24 }}>
        <h2 style={{ marginBottom: 16 }}>Registered Accounts ({usersPage?.totalElements || 0})</h2>
        {loadingUsers ? (
          <CardsSkeleton count={2} />
        ) : usersErr ? (
          <ErrorState message={getErrorMessage(usersErr)} onRetry={() => refetchUsers()} />
        ) : (
          <div style={{ overflowX: 'auto' }}>
            <table style={{ width: '100%', borderCollapse: 'collapse', textAlign: 'left', fontSize: '0.9rem' }}>
              <thead>
                <tr style={{ borderBottom: '1px solid var(--border)' }}>
                  <th style={{ padding: '10px 8px' }}>Name</th>
                  <th style={{ padding: '10px 8px' }}>Email</th>
                  <th style={{ padding: '10px 8px' }}>Role</th>
                  <th style={{ padding: '10px 8px' }}>Status</th>
                  <th style={{ padding: '10px 8px' }}>Action</th>
                </tr>
              </thead>
              <tbody>
                {usersPage?.content.map((user) => (
                  <tr key={user.id} style={{ borderBottom: '1px solid var(--border)' }}>
                    <td style={{ padding: '10px 8px' }}>{user.firstName} {user.lastName}</td>
                    <td style={{ padding: '10px 8px' }}>{user.email}</td>
                    <td style={{ padding: '10px 8px' }}><span className="kv-badge kv-badge--neutral">{user.type}</span></td>
                    <td style={{ padding: '10px 8px' }}><span className="kv-badge kv-badge--gold">{user.status}</span></td>
                    <td style={{ padding: '10px 8px' }}>
                      <select
                        value={user.status}
                        aria-label={`Change status for ${user.email}`}
                        onChange={(e) => handleStatusChange(user.id, e.target.value as UserStatus)}
                        style={{ padding: '6px 10px', borderRadius: 8, border: '1px solid var(--border)', background: 'var(--bg-color)', color: 'var(--text-color)' }}
                      >
                        <option value="ACTIVE">ACTIVE</option>
                        <option value="BLOCKED">BLOCKED</option>
                        <option value="DELETED">DELETED</option>
                      </select>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      <section className="kv-card" style={{ padding: 24 }}>
        <h2 style={{ marginBottom: 16 }}>Recent Platform Bookings ({bookingsPage?.totalElements || 0})</h2>
        {loadingBookings ? (
          <CardsSkeleton count={2} />
        ) : (
          <div className="kv-provider-list">
            {bookingsPage?.content.map((b) => (
              <div key={b.id} className="kv-card kv-provider-item">
                <div>
                  <span style={{ fontFamily: 'monospace', fontWeight: 700, color: 'var(--accent)' }}>
                    {b.bookingReference}
                  </span>
                  <h3>{b.hallName}</h3>
                  <p>{b.eventDate} • {b.startTime.slice(0, 5)}–{b.endTime.slice(0, 5)} • {b.contactName}</p>
                </div>
                <div style={{ display: 'flex', alignItems: 'center', gap: 14 }}>
                  <BookingStatusBadge status={b.status} />
                  <strong>₹{b.totalAmount.toLocaleString('en-IN')}</strong>
                </div>
              </div>
            ))}
          </div>
        )}
      </section>
    </div>
  )
}

export default AdminDashboard
