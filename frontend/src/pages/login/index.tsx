import { useEffect, useState } from 'react'
import { Link, useLocation, useNavigate } from 'react-router-dom'
import { useDispatch, useSelector } from 'react-redux'
import { toast } from 'react-toastify'
import CommonFormField from '@components/commonformfield'
import { useLogin } from 'src/queries/useLogin'
import { adminRoutes, blockedRoutes, deletedRoutes, providerRoutes, userRoutes } from 'src/routes'
import { updateCommonDataAction } from 'src/store/actions/commonData'
import { updateToInitialState } from 'src/store/reducer/common'
import type { RootState } from 'src/store/store'
import type { FormData } from 'src/typing/common'
import { getErrorMessage } from '@utils/ApiClient'
import './login.scss'

export type LoginKey = 'email' | 'password'

const INITIAL_FORM: Record<LoginKey, FormData> = {
  email: {
    key: 'email',
    value: '',
    label: 'Email Address',
    placeholder: 'you@example.com',
    isRequired: true,
    error: '',
    type: 'email',
  },
  password: {
    key: 'password',
    value: '',
    label: 'Password',
    placeholder: 'Enter your password',
    isRequired: true,
    error: '',
    type: 'password',
  },
}

const DEFAULT_AVATAR =
  'https://res.cloudinary.com/dt6osnwe3/image/upload/v1767380077/117964202-abstract-sign-avatar-men-icon-male-profile-white-symbol-on-gray-circle-background-vector_ggjlyn.avif'

const Login: React.FC = () => {
  const navigate = useNavigate()
  const location = useLocation()
  const dispatch = useDispatch()
  const { mutate, isPending } = useLogin()
  const [formData, setFormData] = useState<Record<LoginKey, FormData>>(INITIAL_FORM)

  const isLoggedIn = useSelector((state: RootState) => state.commonDataReducer?.isLogged)
  const userStatus = useSelector((state: RootState) => state.commonDataReducer?.metaData?.userStatus)

  const redirectFrom = (location.state as { from?: string } | null)?.from

  useEffect(() => {
    if (!isLoggedIn) {
      dispatch(updateToInitialState())
      return
    }
    if (userStatus === 'ACTIVE') {
      navigate(redirectFrom || '/venues', { replace: true })
    } else if (userStatus === 'BLOCKED') {
      navigate('/blocked', { replace: true })
    } else if (userStatus === 'DELETED') {
      navigate('/deleted', { replace: true })
    }
  }, [isLoggedIn, userStatus, dispatch, navigate, redirectFrom])

  const handleChange = (key: LoginKey, value: string) => {
    setFormData((prev) => ({
      ...prev,
      [key]: { ...prev[key], value, error: '' },
    }))
  }

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (isPending) return

    const emailRegex = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/
    let valid = true
    const updated = { ...formData }

      ; (Object.keys(formData) as LoginKey[]).forEach((key) => {
        const val = formData[key].value.trim()
        let error = ''
        if (!val) {
          error = `${formData[key].label} is required`
          valid = false
        } else if (key === 'email' && !emailRegex.test(val)) {
          error = 'Please enter a valid email address'
          valid = false
        }
        updated[key] = { ...formData[key], error }
      })

    setFormData(updated)
    if (!valid) return

    mutate(
      {
        email: formData.email.value.trim(),
        password: formData.password.value,
      },
      {
        onSuccess: (response) => {
          const { status, type, firstName, lastName, id, email, mobile, profile } = response.data
          const routeMapping = {
            USER: userRoutes,
            ADMIN: adminRoutes,
            PROVIDER: providerRoutes,
          }
          const statusMappedRoutes = {
            BLOCKED: blockedRoutes,
            DELETED: deletedRoutes,
            ACTIVE: routeMapping[type],
          }

          if (status === 'ACTIVE') {
            toast.success(`Welcome back, ${firstName}!`)
            dispatch(updateCommonDataAction('routes', statusMappedRoutes[status]))
            dispatch(updateCommonDataAction('isLogged', true))
            dispatch(
              updateCommonDataAction('metaData', {
                id,
                email,
                mobile,
                userStatus: status,
                userType: type,
                userName: `${firstName} ${lastName}`,
                profile: profile || DEFAULT_AVATAR,
              })
            )
            const roleHome =
              type === 'ADMIN'
                ? '/admin/dashboard'
                : type === 'PROVIDER'
                  ? '/provider/dashboard'
                  : '/venues'
            navigate(redirectFrom || roleHome, { replace: true })
          } else {
            navigate(status === 'BLOCKED' ? '/blocked' : '/deleted', { replace: true })
          }
        },
        onError: (error) => {
          toast.error(getErrorMessage(error, 'Invalid email or password'))
        },
      }
    )
  }

  return (
    <div className="kv-auth-page">
      <div className="kv-card kv-auth-card">
        <div className="kv-auth-card__header">
          <span className="kv-badge kv-badge--gold">Kalyan Vedic Account</span>
          <h1>Sign In</h1>
          <p>Access your reservations, event builder, and curated venues.</p>
        </div>

        <form onSubmit={handleSubmit} noValidate className="kv-auth-card__form">
          <CommonFormField formData={formData} handleChange={handleChange} />

          <div className="kv-auth-card__links">
            <Link to="/reset-password">Forgot or change password?</Link>
          </div>

          <button type="submit" className="kv-btn kv-btn--primary kv-auth-card__submit" disabled={isPending}>
            {isPending ? 'Signing In...' : 'Sign In'}
          </button>
        </form>

        <div className="kv-auth-card__footer">
          <span>New to Kalyan Vedic?</span>
          <Link to="/registration" className="kv-auth-card__cta-link">
            Create an Account
          </Link>
        </div>
      </div>
    </div>
  )
}

export default Login
