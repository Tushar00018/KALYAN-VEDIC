import React, { useEffect, useRef, useState } from 'react'
import { Outlet, useNavigate } from 'react-router-dom'
import { IoMenu, IoCartOutline } from 'react-icons/io5'
import { IoIosNotificationsOutline } from 'react-icons/io'
import { CheckCircle, MessageSquare, AlertTriangle } from 'lucide-react'; 
import Badge from '@mui/material/Badge'
import { useSelector } from 'react-redux'
import { sideBars } from '@utils/common'
import { RootState } from 'src/store/store'
import { FormData } from 'src/typing/common'
import CommonFormField from '@components/commonformfield'
import { useDebounce } from 'src/hooks/useDebounce'
import { useGetSearchServices } from 'src/queries/useGetSearchServices'
import { useLogout } from 'src/queries/useLogout'
import './mainLayout.scss'
import { BreadCrumb } from 'src/store/reducer/common';
import { IoIosArrowForward } from "react-icons/io";

export type SearchBarKey = 'search'

const initialFormState: Record<SearchBarKey, FormData> = {
  search: {
    key: 'search',
    value: '',
    label: 'Search for Services',
    isRequired: true,
    error: '',
    type: 'search',
    options: [],
    showLabel: false,
  },
}

const userTypeMapping = {
  ADMIN: 'Admin',
  USER: 'Customer',
  PROVIDER: 'Provider',
}

const MainLayout: React.FC = () => {
  const navigate = useNavigate();
  const profileRef = useRef<HTMLSpanElement | null>(null);
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [showNotifications, setShowNotifications] = useState(false);
  const [showProfile, setShowProfile] = useState(false);
  const [formData, setFormData] = useState(initialFormState);
  const searchValue = formData.search.value;
  const debouncedSearch = useDebounce(searchValue);
  const { mutate: logout } = useLogout();
  const { data, isPending } = useGetSearchServices(debouncedSearch);
  const { userName, email, mobile, profile, userType } = useSelector((state: RootState) => state.commonDataReducer.metaData);
  const breadCrumb = useSelector((state: RootState) => state.commonDataReducer.breadCrumb);

  useEffect(() => {
    if (!isPending && data) {
      setFormData((prev) => ({
        ...prev,
        search: { ...prev.search, options: data as string[] },
      }))
    }
  }, [data, isPending])

  useEffect(() => {
    const handleClickOutside = (event: MouseEvent) => {
      if (profileRef.current && !profileRef.current.contains(event.target as Node)) {
        setShowProfile(false);
        setShowNotifications(false);
      }
    }

    document.addEventListener('mousedown', handleClickOutside)
    return () => document.removeEventListener('mousedown', handleClickOutside)
  }, [])

  const toggleSidebar = () => setSidebarOpen((prev) => !prev);

  const toggleProfile = () => {
    setShowProfile((prev) => !prev);
    setShowNotifications(false);
  };

  const toggleNotification = () => {
    setShowProfile(false);
    setShowNotifications((prev) => !prev);
  };

  const handleSidebarClick = (path: string) => {
    navigate(path)
    setSidebarOpen(false)
  }

  const handleChange = (key: SearchBarKey, value: string, isSearch?: boolean) => {
    setFormData((prev) => ({
      ...prev,
      [key]: { ...prev[key], value },
    }))

    if (isSearch) {
      navigate('/services', { state: { value } })
    }
  }

  const handleLogout = () => {
    logout()
    navigate('/logout')
  }

  const handleBreadCrumbClick = (bread: BreadCrumb) => {
    navigate(bread.path, { state: bread.state});
  }
  
  const notifications = [
    { title: 'Booking Confirmed!',type: 'success',  desc: 'Grand Azure Hall confirmed your date.', time: '10 min ago', icon: CheckCircle, color: 'text-emerald-500', bg: 'bg-emerald-50' },
    { title: 'New Message', type: 'alert', desc: 'Lumina Photography sent you a quote.', time: '1 hour ago', icon: MessageSquare, color: 'text-indigo-500', bg: 'bg-indigo-50' },
    { title: 'Payment Reminder',type: 'message', desc: '50% deposit due for your upcoming event.', time: 'Yesterday', icon: AlertTriangle, color: 'text-amber-500', bg: 'bg-amber-50' },
    { title: 'Booking Confirmed!',type: 'success',  desc: 'Grand Azure Hall confirmed your date.', time: '10 min ago', icon: CheckCircle, color: 'text-emerald-500', bg: 'bg-emerald-50' },
    { title: 'New Message', type: 'alert', desc: 'Lumina Photography sent you a quote.', time: '1 hour ago', icon: MessageSquare, color: 'text-indigo-500', bg: 'bg-indigo-50' },
    { title: 'Payment Reminder',type: 'message', desc: '50% deposit due for your upcoming event.', time: 'Yesterday', icon: AlertTriangle, color: 'text-amber-500', bg: 'bg-amber-50' },
    { title: 'Booking Confirmed!',type: 'success',  desc: 'Grand Azure Hall confirmed your date.', time: '10 min ago', icon: CheckCircle, color: 'text-emerald-500', bg: 'bg-emerald-50' },
    { title: 'New Message', type: 'alert', desc: 'Lumina Photography sent you a quote.', time: '1 hour ago', icon: MessageSquare, color: 'text-indigo-500', bg: 'bg-indigo-50' },
    { title: 'Payment Reminder',type: 'message', desc: '50% deposit due for your upcoming event.', time: 'Yesterday', icon: AlertTriangle, color: 'text-amber-500', bg: 'bg-amber-50' },
  ];

  const notificationIcons: Record<typeof notifications[number]['type'] , any> = {
    success: CheckCircle,
    alert: AlertTriangle,
    message: MessageSquare,
  }

  return (
    <div className={`main-layout ${sidebarOpen ? 'sidebar-open' : 'sidebar-close'}`}>
      <aside className="sidebar">
        {sidebarOpen && (
          <>
            <span className="logo" onClick={() => navigate('/dashboard')}>
              KALYAN-VEDIC
            </span>

            <span className="sidebar-icons">
              {sideBars.map(({ label, icon: Icon, path }, index) => (
                <h4 key={index} className="sidebar-content" onClick={() => handleSidebarClick(path)}>
                  <Icon size={24} />
                  <span>{label}</span>
                </h4>
              ))}
            </span>
          </>
        )}
      </aside>
      {sidebarOpen && <div className="overlay" onClick={() => setSidebarOpen(false)} />}
      <div className="page">
        <header className="navbar">
          <span className="toggle-btn">
            {!sidebarOpen && <IoMenu size={24} color="#317cc8" onClick={toggleSidebar} />}
          </span>
          <span className="navbar-content">
            <CommonFormField formData={formData} handleChange={handleChange} />
            <span className="navbar-right">
              <Badge badgeContent={4} color="info">
                <IoCartOutline size={34} />
              </Badge>

              <span className="notification-wrapper" ref={profileRef}>
                <Badge max={5} badgeContent={notifications.length} color="error">
                  <IoIosNotificationsOutline size={34} onClick={toggleNotification} />
                </Badge>

                {showNotifications && (notifications.length > 0 ?
                  <div className="notification-dropdown">
                    <div className="notification-header">
                      <p className="title">Notifications</p>
                      <p className="mark-as-read" onClick={() => {}} >Mark all read</p>
                    </div>
                    {notifications.slice(0, 3).map((notification: any, i) => {
                      const Icon = notificationIcons[notification.type];
                      return (
                        <div key={i} className="notification-item">
                          <div className={`notification-icon ${notification.type}`}>
                            <Icon size={18} />
                          </div>
                          <div className="notification-content">
                            <p className="title">{notification.title}</p>
                            <p className="desc">{notification.desc}</p>
                            <p className="time">{notification.time}</p>
                          </div>
                        </div>
                      );
                    })}
                    <div className="notification-item">
                      <div className="notification-content">
                        <p className="title">View all</p>
                      </div>
                    </div>
                  </div>
                : <div className="notification-dropdown">
                  <div className="notification-header">No open Notifications</div>
                </div>)}
              </span>

              <span className="profile-wrapper" ref={profileRef}>
                <span style={{marginRight: '10px', textAlign: 'end'}} >
                  <span style={{fontWeight: '600'}} >{userName}</span><br />
                  <span style={{fontSize: '12px', color: '#484646'}} >{userType && userTypeMapping[userType]}</span>
                </span>
                <img src={profile} alt="Profile" width={38} height={38} style={{borderRadius: '50%'}} loading="lazy" onClick={toggleProfile} />

                {showProfile && (
                  <div className="profile-card">
                    <div className="card">
                      <img src={profile} alt="Profile" width={80} height={80} loading="lazy" />
                      <p>{userName}</p>
                      <p>{email}</p>
                      <p>{mobile}</p>
                    </div>

                    <h3 className="logout" onClick={handleLogout}>
                      Logout
                    </h3>
                  </div>
                )}
              </span>
            </span>
          </span>
        </header>

        <main className="content">
          <div className="breadcrumb">
            {breadCrumb.length > 0 && breadCrumb.map((bread: BreadCrumb, i) => {
              const isActiveBread = i < breadCrumb.length - 1;
              return (
                <span key={bread.path} className="bread-child">
                  <p className={`${isActiveBread && 'activeBread'}`} onClick={() => isActiveBread ? handleBreadCrumbClick(bread) : {}} >{bread.title}</p>
                  {isActiveBread && <IoIosArrowForward />}
                </span>
              )
            })}
          </div>
          <Outlet />
        </main>

        <footer className="footer">
          <h1>Footer</h1>
        </footer>
      </div>
    </div>
  )
}

export default MainLayout;
