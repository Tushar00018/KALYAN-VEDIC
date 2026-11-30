import { useState } from 'react'
import { FiEye, FiEyeOff } from 'react-icons/fi'
import './CommonFormField.scss'
import type { FormData } from 'src/typing/common'

interface CommonFormFieldProps<K extends string> {
  formData: Record<K, FormData>
  handleChange: (key: K, value: string, isSearch?: boolean) => void
}

function CommonFormField<K extends string>({
  formData,
  handleChange,
}: CommonFormFieldProps<K>) {
  const [isFocused, setIsFocused] = useState(false)
  const [visiblePasswords, setVisiblePasswords] = useState<Record<string, boolean>>({})

  const handleOptionClick = (option: string, fieldKey: K) => {
    handleChange(fieldKey, option, true)
    setIsFocused(false)
  }

  const handleNumberChange = (key: K, value: string) => {
    if (value === '') {
      handleChange(key, value)
      return
    }
    if (!Number.isNaN(Number(value))) {
      handleChange(key, value)
    }
  }

  const togglePasswordVisibility = (key: string) => {
    setVisiblePasswords((prev) => ({ ...prev, [key]: !prev[key] }))
  }

  return (
    <div className="common-form-field">
      {(Object.keys(formData) as K[]).map((fieldKey) => {
        const field = formData[fieldKey]
        const {
          key,
          type,
          value,
          label,
          isRequired,
          error,
          options,
          maxLength,
          showLabel = true,
          placeholder,
        } = field

        if (type === 'text' || type === 'email' || type === 'password') {
          const isPassword = type === 'password'
          const inputType = isPassword
            ? visiblePasswords[key]
              ? 'text'
              : 'password'
            : type

          return (
            <div key={key} className={`${key}-field ${error ? 'field-error' : ''} form-fields`}>
              {showLabel && (
                <label htmlFor={key} className="field-label">
                  {label}
                  {isRequired && <span className="required">*</span>}
                </label>
              )}

              <div className="input-with-action">
                <input
                  id={key}
                  type={inputType}
                  value={value}
                  placeholder={placeholder || label}
                  onChange={(e) => handleChange(fieldKey, e.target.value)}
                  aria-label={label}
                  aria-invalid={Boolean(error)}
                  aria-describedby={error ? `${key}-error` : undefined}
                />
                {isPassword && (
                  <button
                    type="button"
                    className="toggle-password-btn"
                    onClick={() => togglePasswordVisibility(key)}
                    aria-label={visiblePasswords[key] ? `Hide ${label}` : `Show ${label}`}
                  >
                    {visiblePasswords[key] ? <FiEyeOff size={16} /> : <FiEye size={16} />}
                  </button>
                )}
              </div>

              {Boolean(error) && (
                <span id={`${key}-error`} className="error-text" role="alert">
                  {error}
                </span>
              )}
            </div>
          )
        }

        if (type === 'number') {
          return (
            <div key={key} className={`${key}-field ${error ? 'field-error' : ''} form-fields`}>
              {showLabel && (
                <label htmlFor={key} className="field-label">
                  {label}
                  {isRequired && <span className="required">*</span>}
                </label>
              )}

              <input
                id={key}
                type="text"
                inputMode="numeric"
                value={value}
                placeholder={placeholder || label}
                onChange={(e) => {
                  const nextVal = e.target.value
                  if (maxLength && nextVal.length > maxLength) return
                  handleNumberChange(fieldKey, nextVal)
                }}
                aria-label={label}
                aria-invalid={Boolean(error)}
              />

              {Boolean(error) && (
                <span className="error-text" role="alert">
                  {error}
                </span>
              )}
            </div>
          )
        }

        if (type === 'textarea') {
          return (
            <div key={key} className={`${key}-field ${error ? 'field-error' : ''} form-fields`}>
              {showLabel && (
                <label htmlFor={key} className="field-label">
                  {label}
                  {isRequired && <span className="required">*</span>}
                </label>
              )}

              <textarea
                id={key}
                rows={3}
                value={value}
                placeholder={placeholder || label}
                onChange={(e) => handleChange(fieldKey, e.target.value)}
                aria-label={label}
                aria-invalid={Boolean(error)}
              />

              {Boolean(error) && (
                <span className="error-text" role="alert">
                  {error}
                </span>
              )}
            </div>
          )
        }

        if (type === 'select') {
          return (
            <div key={key} className={`${key}-field ${error ? 'field-error' : ''} form-fields`}>
              {showLabel && (
                <label htmlFor={key} className="field-label">
                  {label}
                  {isRequired && <span className="required">*</span>}
                </label>
              )}

              <select
                id={key}
                value={value}
                onChange={(e) => handleChange(fieldKey, e.target.value)}
                required={isRequired}
                aria-label={label}
                aria-invalid={Boolean(error)}
              >
                <option value="" disabled>
                  Select {label}
                </option>
                {options?.map((option) => (
                  <option key={option} value={option}>
                    {option}
                  </option>
                ))}
              </select>

              {Boolean(error) && (
                <span className="error-text" role="alert">
                  {error}
                </span>
              )}
            </div>
          )
        }

        if (type === 'search') {
          return (
            <div key={fieldKey} className={`${fieldKey}-field form-fields ${error ? 'field-error' : ''}`}>
              {showLabel && (
                <label htmlFor={fieldKey} className="field-label">
                  {label}
                  {isRequired && <span className="required">*</span>}
                </label>
              )}

              <input
                id={fieldKey}
                type="search"
                value={value}
                placeholder={placeholder || label}
                aria-label={label}
                onChange={(e) => handleChange(fieldKey, e.target.value)}
                onKeyDown={(e) => {
                  if (e.key === 'Enter' && value.trim()) {
                    handleChange(fieldKey, value.trim(), true)
                    setIsFocused(false)
                  }
                }}
                onFocus={() => setIsFocused(true)}
                onBlur={() => setTimeout(() => setIsFocused(false), 160)}
              />

              {isFocused && options && options.length > 0 && (
                <div className="search-options" role="listbox">
                  {options.map((option) => (
                    <button
                      type="button"
                      key={option}
                      className="option"
                      onMouseDown={() => handleOptionClick(option, fieldKey)}
                    >
                      {option}
                    </button>
                  ))}
                </div>
              )}
            </div>
          )
        }

        return null
      })}
    </div>
  )
}

export default CommonFormField
