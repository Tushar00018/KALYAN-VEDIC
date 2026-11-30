import React, { useEffect, useRef, useState } from 'react'
import { Link, Outlet, useLocation, useNavigate } from 'react-router-dom'
import { useSelector } from 'react-redux'
import {
  FiBell,
  FiCalendar,
  FiGrid,
  FiHelpCircle,
  FiHome,
  FiLogOut,
  FiMail,
  FiMenu,
  FiShoppingBag,
  FiUser,
  FiX,
} from 'react-icons/fi'
import CommonFormField from '@components/commonformfield'
import { useDebounce } from 'src/hooks/useDebounce'
import { useGetSearchServices } from 'src/queries/useGetSearchServices'
import { useUnreadNotificationCount } from 'src/queries/useNotifications'
import type { RootState } from 'src/store/store'
import type { FormData } from 'src/typing/common'
import './mainLayout.scss'

type SearchBarKey = 'search'

const DEFAULT_AVATAR =
  'https://res.cloudinary.com/dt6osnwe3/image/upload/v1767380077/117964202-abstract-sign-avatar-men-icon-male-profile-white-symbol-on-gray-circle-background-vector_ggjlyn.avif'

const MainLayout: React.FC = () => {
  const navigate = useNavigate()
  const location = useLocation()
  const profileRef = useRef<HTMLDivElement | null>(null)
  const [mobileMenuOpen, setMobileMenuOpen] = useState(false)
  const [showProfileMenu, setShowProfileMenu] = useState(false)

  const { isLogged, metaData } = useSelector((state: RootState) => state.commonDataReducer)
  const draft = useSelector((state: RootState) => state.bookingDraftReducer)
  const cartCount = (draft.hall ? 1 : 0) + draft.addons.length

  const [formData, setFormData] = useState<Record<SearchBarKey, FormData>>({
    search: {
      key: 'search',
      value: '',
      label: 'Search halls, catering, decor...',
      isRequired: false,
      error: '',
      type: 'search',
      options: [],
      showLabel: false,
    },
  })

  const debouncedQuery = useDebounce(formData.search.value, 350)
  const { data: suggestions } = useGetSearchServices(debouncedQuery)
  const { data: unreadCount = 0 } = useUnreadNotificationCount(isLogged)

  const searchFormData: Record<SearchBarKey, FormData> = {
    search: {
      ...formData.search,
      options: suggestions || [],
    },
  }

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (profileRef.current && !profileRef.current.contains(event.target as Node)) {
        setShowProfileMenu(false)
      }
    }
    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [])

  const closeMenus = () => {
    setMobileMenuOpen(false)
    setShowProfileMenu(false)
  }

  const handleSearchChange = (key: SearchBarKey, value: string, isSearch?: boolean) => {
    setFormData((prev) => ({
      ...prev,
      [key]: { ...prev[key], value },
    }))
    if (isSearch && value.trim()) {
      closeMenus()
      navigate(`/venues?search=${encodeURIComponent(value.trim())}`)
    }
  }

  const navLinks = [
    { to: '/', label: 'Home', icon: FiHome },
    { to: '/venues', label: 'Explore Halls & Services', icon: FiGrid },
    ...(isLogged ? [{ to: '/bookings', label: 'My Bookings', icon: FiCalendar }] : []),
    ...(isLogged && metaData.userType === 'PROVIDER'
      ? [{ to: '/provider/dashboard', label: 'Provider Studio', icon: FiGrid }]
      : []),
    ...(isLogged && metaData.userType === 'ADMIN'
      ? [{ to: '/admin/dashboard', label: 'Admin Console', icon: FiGrid }]
      : []),
    { to: '/faq', label: 'FAQ', icon: FiHelpCircle },
    { to: '/contact', label: 'Support', icon: FiMail },
  ]

  return (
    <div className="kv-shell">
      <header className="kv-navbar">
        <div className="kv-container kv-navbar__inner">
          <div className="kv-navbar__left">
            <button
              type="button"
              className="kv-navbar__menu-btn"
              onClick={() => setMobileMenuOpen((p) => !p)}
              aria-label="Toggle navigation menu"
            >
              {mobileMenuOpen ? <FiX size={22} /> : <FiMenu size={22} />}
            </button>
            <Link to="/" className="kv-navbar__brand">
              <span className="kv-navbar__brand-mark">KV</span>
              <span className="kv-navbar__brand-text">
                <strong>Kalyan Vedic</strong>
                <small>Venues & Ceremonies</small>
              </span>
            </Link>
          </div>

          <nav className="kv-navbar__links" aria-label="Main navigation">
            {navLinks.slice(0, 4).map((link) => (
              <Link
                key={link.to}
                to={link.to}
                className={`kv-navbar__link ${location.pathname === link.to ? 'active' : ''}`}
              >
                {link.label}
              </Link>
            ))}
          </nav>

          <div className="kv-navbar__search">
            <CommonFormField formData={searchFormData} handleChange={handleSearchChange} />
          </div>

          <div className="kv-navbar__actions">
            <button
              type="button"
              className="kv-icon-btn"
              onClick={() => navigate('/checkout')}
              aria-label={`Event checkout (${cartCount} items)`}
              title="Event Builder & Checkout"
            >
              <FiShoppingBag size={20} />
              {cartCount > 0 && <span className="kv-icon-btn__badge">{cartCount}</span>}
            </button>

            {isLogged ? (
              <>
                <button
                  type="button"
                  className="kv-icon-btn"
                  onClick={() => navigate('/notifications')}
                  aria-label={`Notifications (${unreadCount} unread)`}
                  title="Notifications"
                >
                  <FiBell size={20} />
                  {unreadCount > 0 && <span className="kv-icon-btn__badge">{unreadCount}</span>}
                </button>

                <div className="kv-profile-menu" ref={profileRef}>
                  <button
                    type="button"
                    className="kv-profile-trigger"
                    onClick={() => setShowProfileMenu((prev) => !prev)}
                    aria-expanded={showProfileMenu}
                    aria-label="Open account menu"
                  >
                    <img src={metaData.profile || DEFAULT_AVATAR} alt={metaData.userName || 'User'} />
                    <span className="kv-profile-trigger__name">{metaData.userName || 'Account'}</span>
                  </button>

                  {showProfileMenu && (
                    <div className="kv-card kv-profile-dropdown">
                      <div className="kv-profile-dropdown__header">
                        <strong>{metaData.userName}</strong>
                        <span>{metaData.email}</span>
                        <span className="kv-badge kv-badge--gold">{metaData.userType}</span>
                      </div>
                      <Link to="/profile" className="kv-profile-dropdown__item" onClick={closeMenus}>
                        <FiUser size={15} /> My Profile & Security
                      </Link>
                      <Link to="/bookings" className="kv-profile-dropdown__item" onClick={closeMenus}>
                        <FiCalendar size={15} /> My Bookings
                      </Link>
                      {metaData.userType === 'PROVIDER' && (
                        <Link to="/provider/dashboard" className="kv-profile-dropdown__item" onClick={closeMenus}>
                          <FiGrid size={15} /> Provider Studio
                        </Link>
                      )}
                      {metaData.userType === 'ADMIN' && (
                        <Link to="/admin/dashboard" className="kv-profile-dropdown__item" onClick={closeMenus}>
                          <FiGrid size={15} /> Admin Console
                        </Link>
                      )}
                      <button
                        type="button"
                        className="kv-profile-dropdown__item kv-profile-dropdown__item--danger"
                        onClick={() => {
                          closeMenus()
                          navigate('/logout')
                        }}
                      >
                        <FiLogOut size={15} /> Sign Out
                      </button>
                    </div>
                  )}
                </div>
              </>
            ) : (
              <div className="kv-auth-buttons">
                <Link to="/login" className="kv-btn kv-btn--ghost">
                  Sign In
                </Link>
                <Link to="/registration" className="kv-btn kv-btn--primary">
                  Get Started
                </Link>
              </div>
            )}
          </div>
        </div>

        {mobileMenuOpen && (
          <div className="kv-mobile-drawer">
            <div className="kv-mobile-drawer__search">
              <CommonFormField formData={searchFormData} handleChange={handleSearchChange} />
            </div>
            {navLinks.map(({ to, label, icon: Icon }) => (
              <Link key={to} to={to} className="kv-mobile-drawer__link" onClick={closeMenus}>
                <Icon size={17} /> {label}
              </Link>
            ))}
          </div>
        )}
      </header>

      <main className="kv-main">
        <Outlet />
      </main>

      <footer className="kv-footer">
        <div className="kv-container kv-footer__grid">
          <div>
            <div className="kv-navbar__brand">
              <span className="kv-navbar__brand-mark">KV</span>
              <span className="kv-navbar__brand-text">
                <strong>Kalyan Vedic</strong>
                <small>Sacred Celebrations, Seamless Booking</small>
              </span>
            </div>
            <p className="kv-footer__about">
              Curated convention halls, mandapams, sattvic catering, floral decor, and live music
              with real-time hourly slot locking and transparent refunds.
            </p>
          </div>
          <div>
            <h4>Discover</h4>
            <ul>
              <li><Link to="/venues">Convention Halls</Link></li>
              <li><Link to="/venues?category=FOOD">Catering Services</Link></li>
              <li><Link to="/venues?category=DECOR">Event Decoration</Link></li>
              <li><Link to="/venues?category=MEDIA">Photography</Link></li>
            </ul>
          </div>
          <div>
            <h4>Support</h4>
            <ul>
              <li><Link to="/faq">FAQs & Policies</Link></li>
              <li><Link to="/contact">Contact Us</Link></li>
              <li><Link to="/bookings">Manage Bookings</Link></li>
            </ul>
          </div>
        </div>
        <div className="kv-container kv-footer__bottom">
          <span>© {new Date().getFullYear()} Kalyan Vedic Platform. All rights reserved.</span>
          <span>Secure payments • Instant slot lock • 24/7 support</span>
        </div>
      </footer>
    </div>
  )
}

export default MainLayout;
