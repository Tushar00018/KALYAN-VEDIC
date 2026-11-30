import React, { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { toast } from 'react-toastify'
import CommonFormField from '@components/commonformfield'
import { useRegister } from 'src/queries/useRegistration'
import type { FormData } from 'src/typing/common'
import { ApiError, getErrorMessage } from '@utils/ApiClient'
import '../login/login.scss'

export type RegistrationFormKey =
  | 'firstName'
  | 'lastName'
  | 'email'
  | 'mobile'
  | 'password'
  | 'userType'

const INITIAL_FORM: Record<RegistrationFormKey, FormData> = {
  firstName: {
    key: 'firstName',
    value: '',
    label: 'First Name',
    placeholder: 'Aarav',
    isRequired: true,
    error: '',
    type: 'text',
  },
  lastName: {
    key: 'lastName',
    value: '',
    label: 'Last Name',
    placeholder: 'Sharma',
    isRequired: true,
    error: '',
    type: 'text',
  },
  email: {
    key: 'email',
    value: '',
    label: 'Email Address',
    placeholder: 'aarav@example.com',
    isRequired: true,
    error: '',
    type: 'email',
  },
  mobile: {
    key: 'mobile',
    value: '',
    label: 'Mobile Number',
    placeholder: '10-digit mobile number',
    isRequired: true,
    error: '',
    type: 'number',
    maxLength: 10,
  },
  password: {
    key: 'password',
    value: '',
    label: 'Password',
    placeholder: 'Minimum 8 characters',
    isRequired: true,
    error: '',
    type: 'password',
  },
  userType: {
    key: 'userType',
    value: 'USER',
    label: 'Account Type',
    isRequired: true,
    error: '',
    type: 'select',
    options: ['USER', 'PROVIDER'],
  },
}

const Registration: React.FC = () => {
  const [formData, setFormData] = useState<Record<RegistrationFormKey, FormData>>(INITIAL_FORM)
  const { mutate, isPending } = useRegister()
  const navigate = useNavigate()

  const handleFormChange = (key: RegistrationFormKey, value: string) => {
    setFormData((prev) => ({
      ...prev,
      [key]: { ...prev[key], value, error: '' },
    }))
  }

  const handleSaveClick = (e: React.FormEvent) => {
    e.preventDefault()
    if (isPending) return

    const emailRegex = /^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\.[A-Za-z]{2,}$/
    let valid = true
    const nextState = { ...formData }

    ;(Object.keys(formData) as RegistrationFormKey[]).forEach((key) => {
      const value = formData[key].value.trim()
      let error = ''
      if (formData[key].isRequired && !value) {
        error = `${formData[key].label} is required`
        valid = false
      } else if (key === 'email' && !emailRegex.test(value)) {
        error = 'Please enter a valid email address'
        valid = false
      } else if (key === 'mobile' && !/^[0-9]{10}$/.test(value)) {
        error = 'Mobile number must be 10 digits'
        valid = false
      } else if (key === 'password' && value.length < 8) {
        error = 'Password must be at least 8 characters'
        valid = false
      }
      nextState[key] = { ...formData[key], error }
    })

    setFormData(nextState)
    if (!valid) return

    mutate(
      {
        email: formData.email.value.trim(),
        password: formData.password.value,
        firstName: formData.firstName.value.trim(),
        lastName: formData.lastName.value.trim(),
        mobile: formData.mobile.value.trim(),
        type: formData.userType.value === 'PROVIDER' ? 'PROVIDER' : 'USER',
      },
      {
        onSuccess: () => {
          toast.success('Account created! Please sign in.')
          navigate('/login', { replace: true })
        },
        onError: (error) => {
          if (error instanceof ApiError && error.fieldErrors) {
            setFormData((prev) => {
              const updated = { ...prev }
              Object.entries(error.fieldErrors || {}).forEach(([field, msg]) => {
                if (field in updated) {
                  const typedKey = field as RegistrationFormKey
                  updated[typedKey] = { ...updated[typedKey], error: msg }
                }
              })
              return updated
            })
          }
          toast.error(getErrorMessage(error, 'Registration failed'))
        },
      }
    )
  }

  return (
    <div className="kv-auth-page">
      <div className="kv-card kv-auth-card">
        <div className="kv-auth-card__header">
          <span className="kv-badge kv-badge--gold">Join Kalyan Vedic</span>
          <h1>Create Account</h1>
          <p>Book convention halls or partner as a venue & event provider.</p>
        </div>

        <form onSubmit={handleSaveClick} noValidate className="kv-auth-card__form">
          <CommonFormField formData={formData} handleChange={handleFormChange} />
          <button
            type="submit"
            className="kv-btn kv-btn--primary kv-auth-card__submit"
            disabled={isPending}
          >
            {isPending ? 'Creating Account...' : 'Create Account'}
          </button>
        </form>

        <div className="kv-auth-card__footer">
          <span>Already have an account?</span>
          <Link to="/login" className="kv-auth-card__cta-link">
            Sign In
          </Link>
        </div>
      </div>
    </div>
  )
}

export default Registration
