import React from 'react'
import { useNavigate } from 'react-router-dom'
import { FiBell, FiCheck, FiCheckCircle } from 'react-icons/fi'
import { toast } from 'react-toastify'
import { CardsSkeleton, EmptyState, ErrorState } from '@components/feedback/FeedbackStates'
import {
  useMarkAllNotificationsRead,
  useMarkNotificationRead,
  useNotifications,
} from 'src/queries/useNotifications'
import { getErrorMessage } from '@utils/ApiClient'
import './notifications.scss'

const NotificationsPage: React.FC = () => {
  const navigate = useNavigate()
  const { data, isLoading, isError, error, refetch } = useNotifications(0, 25, true)
  const { mutate: markRead } = useMarkNotificationRead()
  const { mutate: markAllRead, isPending: markingAll } = useMarkAllNotificationsRead()

  const handleMarkAll = () => {
    markAllRead(undefined, {
      onSuccess: () => toast.success('All notifications marked as read'),
      onError: (err) => toast.error(getErrorMessage(err)),
    })
  }

  return (
    <div className="kv-container kv-notifications-page">
      <div className="kv-notifications-page__head">
        <div>
          <span className="kv-badge kv-badge--gold">Activity Feed</span>
          <h1>Notifications</h1>
        </div>
        {data && data.content.some((n) => !n.read) && (
          <button
            type="button"
            className="kv-btn kv-btn--outline"
            disabled={markingAll}
            onClick={handleMarkAll}
          >
            <FiCheckCircle size={15} /> Mark All Read
          </button>
        )}
      </div>

      {isLoading ? (
        <CardsSkeleton count={3} />
      ) : isError ? (
        <ErrorState message={getErrorMessage(error)} onRetry={() => refetch()} />
      ) : data && data.content.length > 0 ? (
        <div className="kv-notif-list">
          {data.content.map((notif) => (
            <article
              key={notif.id}
              className={`kv-card kv-notif-item ${notif.read ? 'read' : 'unread'}`}
            >
              <div className="kv-notif-item__icon">
                <FiBell size={18} />
              </div>
              <div className="kv-notif-item__body">
                <div className="kv-notif-item__top">
                  <h3>{notif.title}</h3>
                  {!notif.read && <span className="kv-badge kv-badge--gold">New</span>}
                </div>
                <p>{notif.message}</p>
                <small>{new Date(notif.createdAt).toLocaleString()}</small>
              </div>
              <div className="kv-notif-item__actions">
                {notif.referenceId && (
                  <button
                    type="button"
                    className="kv-btn kv-btn--ghost"
                    onClick={() => navigate(`/bookings/${notif.referenceId}`)}
                  >
                    View Booking
                  </button>
                )}
                {!notif.read && (
                  <button
                    type="button"
                    className="kv-btn kv-btn--outline"
                    onClick={() => markRead(notif.id)}
                  >
                    <FiCheck size={14} /> Mark Read
                  </button>
                )}
              </div>
            </article>
          ))}
        </div>
      ) : (
        <EmptyState
          title="You're all caught up"
          description="Booking confirmations, payment receipts, and refund updates will appear here."
          actionLabel="Explore Venues"
          onAction={() => navigate('/venues')}
        />
      )}
    </div>
  )
}

export default NotificationsPage
