import React, { useState } from 'react'
import { toast } from 'react-toastify'
import { FiMail, FiMapPin, FiPhone } from 'react-icons/fi'
import './info.scss'

const ContactPage: React.FC = () => {
  const [name, setName] = useState('')
  const [email, setEmail] = useState('')
  const [message, setMessage] = useState('')

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (!name.trim() || !email.trim() || !message.trim()) {
      toast.error('Please fill in all fields.')
      return
    }
    toast.success('Support inquiry recorded! Our concierge team will respond within 24 hours.')
    setName('')
    setEmail('')
    setMessage('')
  }

  return (
    <div className="kv-container kv-info-page">
      <div className="kv-info-page__head">
        <span className="kv-badge kv-badge--gold">Concierge Support</span>
        <h1>Contact Kalyan Vedic</h1>
        <p>Questions about large ceremony bookings, provider onboarding, or refunds? Reach out.</p>
      </div>

      <div className="kv-contact-grid">
        <div className="kv-card kv-contact-info">
          <h2>Reach Us Directly</h2>
          <p><FiMail size={16} /> support@kalyanvedic.com</p>
          <p><FiPhone size={16} /> +91 80 4123 9876</p>
          <p><FiMapPin size={16} /> Jayanagar 4th Block, Bengaluru, Karnataka</p>
        </div>

        <form onSubmit={handleSubmit} className="kv-card kv-contact-form">
          <h2>Send a Message</h2>
          <input
            type="text"
            placeholder="Your Name"
            value={name}
            onChange={(e) => setName(e.target.value)}
            required
          />
          <input
            type="email"
            placeholder="Email Address"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            required
          />
          <textarea
            rows={4}
            placeholder="Tell us about your event date, hall inquiry, or booking reference..."
            value={message}
            onChange={(e) => setMessage(e.target.value)}
            required
          />
          <button type="submit" className="kv-btn kv-btn--primary">
            Submit Inquiry
          </button>
        </form>
      </div>
    </div>
  )
}

export default ContactPage
