import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import CommonFormField from '@components/commonformfield'
import { useResetPassword } from 'src/queries/useProfile'
import type { FormData } from 'src/typing/common'
import { getErrorMessage } from '@utils/ApiClient'
import '../login/login.scss'

type ResetKey = 'email' | 'oldPassword' | 'newPassword'

const INITIAL_FORM: Record<ResetKey, FormData> = {
  email: {
    key: 'email',
    value: '',
    label: 'Account Email',
    placeholder: 'you@example.com',
    isRequired: true,
    error: '',
    type: 'email',
  },
  oldPassword: {
    key: 'oldPassword',
    value: '',
    label: 'Current Password',
    placeholder: 'Enter current password',
    isRequired: true,
    error: '',
    type: 'password',
  },
  newPassword: {
    key: 'newPassword',
    value: '',
    label: 'New Password',
    placeholder: 'Minimum 8 characters',
    isRequired: true,
    error: '',
    type: 'password',
  },
}

const ResetPassword: React.FC = () => {
  const navigate = useNavigate()
  const [formData, setFormData] = useState<Record<ResetKey, FormData>>(INITIAL_FORM)
  const { mutate, isPending } = useResetPassword()

  const handleChange = (key: ResetKey, value: string) => {
    setFormData((prev) => ({
      ...prev,
      [key]: { ...prev[key], value, error: '' },
    }))
  }

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (isPending) return

    let valid = true
    const next = { ...formData }
    ;(Object.keys(formData) as ResetKey[]).forEach((key) => {
      const val = formData[key].value.trim()
      let error = ''
      if (!val) {
        error = `${formData[key].label} is required`
        valid = false
      } else if ((key === 'oldPassword' || key === 'newPassword') && val.length < 8) {
        error = 'Must be at least 8 characters'
        valid = false
      }
      next[key] = { ...formData[key], error }
    })

    setFormData(next)
    if (!valid) return

    mutate(
      {
        email: formData.email.value.trim(),
        oldPassword: formData.oldPassword.value,
        newPassword: formData.newPassword.value,
      },
      {
        onSuccess: () => {
          toast.success('Password updated successfully! Please sign in.')
          navigate('/login', { replace: true })
        },
        onError: (err) => {
          toast.error(getErrorMessage(err, 'Could not update password'))
        },
      }
    )
  }

  return (
    <div className="kv-auth-page">
      <div className="kv-card kv-auth-card">
        <div className="kv-auth-card__header">
          <span className="kv-badge kv-badge--gold">Account Security</span>
          <h1>Reset Password</h1>
          <p>Verify your current password to set a new credential.</p>
        </div>

        <form onSubmit={handleSubmit} noValidate className="kv-auth-card__form">
          <CommonFormField formData={formData} handleChange={handleChange} />
          <button
            type="submit"
            className="kv-btn kv-btn--primary kv-auth-card__submit"
            disabled={isPending}
          >
            {isPending ? 'Updating...' : 'Update Password'}
          </button>
        </form>

        <div className="kv-auth-card__footer">
          <Link to="/login" className="kv-auth-card__cta-link">
            Back to Sign In
          </Link>
        </div>
      </div>
    </div>
  )
}

export default ResetPassword
