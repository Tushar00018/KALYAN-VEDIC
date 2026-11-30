import React from 'react'
import { FiAlertTriangle, FiInbox, FiRefreshCw } from 'react-icons/fi'
import type { BookingStatus } from 'src/types/api'
import './FeedbackStates.scss'

export const CardsSkeleton: React.FC<{ count?: number }> = ({ count = 6 }) => (
  <div className="kv-grid-cards" aria-busy="true" aria-label="Loading listings">
    {Array.from({ length: count }).map((_, idx) => (
      <div key={idx} className="kv-card kv-skeleton-card">
        <div className="kv-skeleton kv-skeleton-card__img" />
        <div className="kv-skeleton-card__body">
          <div className="kv-skeleton kv-skeleton-card__line kv-skeleton-card__line--title" />
          <div className="kv-skeleton kv-skeleton-card__line" />
          <div className="kv-skeleton kv-skeleton-card__line kv-skeleton-card__line--short" />
        </div>
      </div>
    ))}
  </div>
)

export const DetailSkeleton: React.FC = () => (
  <div className="kv-container kv-detail-skeleton" aria-busy="true" aria-label="Loading venue details">
    <div className="kv-skeleton kv-detail-skeleton__hero" />
    <div className="kv-detail-skeleton__cols">
      <div className="kv-skeleton kv-detail-skeleton__left" />
      <div className="kv-skeleton kv-detail-skeleton__right" />
    </div>
  </div>
)

interface EmptyStateProps {
  title: string
  description: string
  actionLabel?: string
  onAction?: () => void
}

export const EmptyState: React.FC<EmptyStateProps> = ({
  title,
  description,
  actionLabel,
  onAction,
}) => (
  <div className="kv-card kv-state-box" role="status">
    <div className="kv-state-box__icon">
      <FiInbox size={28} />
    </div>
    <h3>{title}</h3>
    <p>{description}</p>
    {actionLabel && onAction && (
      <button type="button" className="kv-btn kv-btn--primary" onClick={onAction}>
        {actionLabel}
      </button>
    )}
  </div>
)

interface ErrorStateProps {
  title?: string
  message: string
  onRetry?: () => void
}

export const ErrorState: React.FC<ErrorStateProps> = ({
  title = 'Unable to load data',
  message,
  onRetry,
}) => (
  <div className="kv-card kv-state-box kv-state-box--error" role="alert">
    <div className="kv-state-box__icon kv-state-box__icon--error">
      <FiAlertTriangle size={28} />
    </div>
    <h3>{title}</h3>
    <p>{message}</p>
    {onRetry && (
      <button type="button" className="kv-btn kv-btn--outline" onClick={onRetry}>
        <FiRefreshCw size={15} /> Try Again
      </button>
    )}
  </div>
)

interface ConfirmDialogProps {
  open: boolean
  title: string
  description: string
  confirmLabel?: string
  cancelLabel?: string
  isLoading?: boolean
  danger?: boolean
  children?: React.ReactNode
  onConfirm: () => void
  onCancel: () => void
}

export const ConfirmDialog: React.FC<ConfirmDialogProps> = ({
  open,
  title,
  description,
  confirmLabel = 'Confirm',
  cancelLabel = 'Cancel',
  isLoading = false,
  danger = false,
  children,
  onConfirm,
  onCancel,
}) => {
  if (!open) return null

  return (
    <div className="kv-modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="kv-confirm-title">
      <div className="kv-card kv-modal">
        <h3 id="kv-confirm-title">{title}</h3>
        <p className="kv-modal__desc">{description}</p>
        {children && <div className="kv-modal__body">{children}</div>}
        <div className="kv-modal__actions">
          <button
            type="button"
            className="kv-btn kv-btn--outline"
            onClick={onCancel}
            disabled={isLoading}
          >
            {cancelLabel}
          </button>
          <button
            type="button"
            className={`kv-btn ${danger ? 'kv-btn--danger' : 'kv-btn--primary'}`}
            onClick={onConfirm}
            disabled={isLoading}
          >
            {isLoading ? 'Processing...' : confirmLabel}
          </button>
        </div>
      </div>
    </div>
  )
}

const STATUS_CLASS: Record<BookingStatus, string> = {
  CONFIRMED: 'kv-badge--emerald',
  PENDING_PAYMENT: 'kv-badge--gold',
  PAYMENT_FAILED: 'kv-badge--danger',
  EXPIRED: 'kv-badge--neutral',
  CANCELLED: 'kv-badge--danger',
  REFUND_INITIATED: 'kv-badge--gold',
  REFUNDED: 'kv-badge--emerald',
}

export const BookingStatusBadge: React.FC<{ status: BookingStatus }> = ({ status }) => (
  <span className={`kv-badge ${STATUS_CLASS[status] || 'kv-badge--neutral'}`}>
    {status.replace(/_/g, ' ')}
  </span>
)
