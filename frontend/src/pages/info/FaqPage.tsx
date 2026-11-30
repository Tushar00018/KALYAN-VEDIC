import React, { useState } from 'react'
import { FiChevronDown } from 'react-icons/fi'
import './info.scss'

const FAQS = [
  {
    q: 'How does Kalyan Vedic prevent double-bookings on the same convention hall?',
    a: 'Every reservation hold acquires a PostgreSQL row-level pessimistic lock on the venue and date, checking overlapping hourly windows before creating a 15-minute exclusive hold.',
  },
  {
    q: 'What happens if my payment fails or my browser refreshes during checkout?',
    a: 'Your 15-minute slot hold stays protected while our idempotent checkout preserves your order state. You can retry payment or generate a fresh order without duplicate charges.',
  },
  {
    q: 'What is the cancellation and refund policy?',
    a: 'Confirmed bookings cancelled 72+ hours before the event start receive a 100% refund. Cancellations between 24 and 72 hours receive a 50% refund.',
  },
  {
    q: 'Can I book catering, decoration, and photography along with the hall?',
    a: 'Yes! Add any event services to your Event Builder from the catalog or the venue detail page and pay for the complete celebration in one checkout.',
  },
]

const FaqPage: React.FC = () => {
  const [openIdx, setOpenIdx] = useState<number | null>(0)

  return (
    <div className="kv-container kv-info-page">
      <div className="kv-info-page__head">
        <span className="kv-badge kv-badge--gold">Help Center</span>
        <h1>Frequently Asked Questions</h1>
        <p>Everything you need to know about hourly hall bookings, payments, and refunds.</p>
      </div>

      <div className="kv-faq-list">
        {FAQS.map((item, idx) => {
          const isOpen = openIdx === idx
          return (
            <div key={item.q} className="kv-card kv-faq-item">
              <button
                type="button"
                className="kv-faq-item__trigger"
                aria-expanded={isOpen}
                onClick={() => setOpenIdx(isOpen ? null : idx)}
              >
                <span>{item.q}</span>
                <FiChevronDown className={isOpen ? 'rotated' : ''} size={18} />
              </button>
              {isOpen && <p className="kv-faq-item__answer">{item.a}</p>}
            </div>
          )
        })}
      </div>
    </div>
  )
}

export default FaqPage
