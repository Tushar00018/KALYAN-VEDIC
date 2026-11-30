import React, { useState } from 'react'
import { useDispatch, useSelector } from 'react-redux'
import { toast } from 'react-toastify'
import { FiLock, FiUser } from 'react-icons/fi'
import CommonFormField from '@components/commonformfield'
import { ErrorState } from '@components/feedback/FeedbackStates'
import { useChangePassword, useProfile, useUpdateProfile } from 'src/queries/useProfile'
import { updateCommonDataAction } from 'src/store/actions/commonData'
import type { RootState } from 'src/store/store'
import type { FormData } from 'src/typing/common'
import type { UserDto } from 'src/types/api'
import { getErrorMessage } from '@utils/ApiClient'
import './profile.scss'

type ProfileKey = 'firstName' | 'lastName' | 'mobile' | 'address'
type PasswordKey = 'oldPassword' | 'newPassword'

interface PersonalDetailsFormProps {
  initialProfile?: UserDto
  isSavingProfile: boolean
  onSave: (payload: { firstName: string; lastName: string; mobile: string; address: string }) => void
}

const PersonalDetailsForm: React.FC<PersonalDetailsFormProps> = ({
  initialProfile,
  isSavingProfile,
  onSave,
}) => {
  const [profileForm, setProfileForm] = useState<Record<ProfileKey, FormData>>({
    firstName: {
      key: 'firstName',
      value: initialProfile?.firstName || '',
      label: 'First Name',
      isRequired: true,
      error: '',
      type: 'text',
    },
    lastName: {
      key: 'lastName',
      value: initialProfile?.lastName || '',
      label: 'Last Name',
      isRequired: true,
      error: '',
      type: 'text',
    },
    mobile: {
      key: 'mobile',
      value: initialProfile?.mobile || '',
      label: 'Mobile Number',
      isRequired: true,
      error: '',
      type: 'number',
      maxLength: 10,
    },
    address: {
      key: 'address',
      value: initialProfile?.address || '',
      label: 'City / Address',
      isRequired: false,
      error: '',
      type: 'text',
    },
  })

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    onSave({
      firstName: profileForm.firstName.value.trim(),
      lastName: profileForm.lastName.value.trim(),
      mobile: profileForm.mobile.value.trim(),
      address: profileForm.address.value.trim(),
    })
  }

  return (
    <form onSubmit={handleSubmit} className="kv-profile-panel__form">
      <CommonFormField
        formData={profileForm}
        handleChange={(k, v) =>
          setProfileForm((prev) => ({ ...prev, [k]: { ...prev[k], value: v, error: '' } }))
        }
      />
      <button type="submit" className="kv-btn kv-btn--primary" disabled={isSavingProfile}>
        {isSavingProfile ? 'Saving...' : 'Save Changes'}
      </button>
    </form>
  )
}

const ProfilePage: React.FC = () => {
  const dispatch = useDispatch()
  const metaData = useSelector((state: RootState) => state.commonDataReducer.metaData)
  const { data: profile, isLoading, error, refetch } = useProfile(true)
  const { mutate: updateProfile, isPending: isSavingProfile } = useUpdateProfile()
  const { mutate: changePassword, isPending: isChangingPass } = useChangePassword()

  const [passwordForm, setPasswordForm] = useState<Record<PasswordKey, FormData>>({
    oldPassword: { key: 'oldPassword', value: '', label: 'Current Password', isRequired: true, error: '', type: 'password' },
    newPassword: { key: 'newPassword', value: '', label: 'New Password', isRequired: true, error: '', type: 'password' },
  })

  const handleProfileSave = (payload: {
    firstName: string
    lastName: string
    mobile: string
    address: string
  }) => {
    updateProfile(payload, {
      onSuccess: (updated) => {
        toast.success('Profile updated successfully')
        dispatch(
          updateCommonDataAction('metaData', {
              ...metaData,
              mobile: updated.mobile,
              userName: `${updated.firstName} ${updated.lastName}`,
            })
          )
        },
        onError: (err) => toast.error(getErrorMessage(err, 'Failed to update profile')),
      }
    )
  }

  const handlePasswordSave = (e: React.FormEvent) => {
    e.preventDefault()
    if (passwordForm.newPassword.value.length < 8) {
      setPasswordForm((prev) => ({
        ...prev,
        newPassword: { ...prev.newPassword, error: 'Password must be at least 8 characters' },
      }))
      return
    }
    changePassword(
      {
        oldPassword: passwordForm.oldPassword.value,
        newPassword: passwordForm.newPassword.value,
      },
      {
        onSuccess: () => {
          toast.success('Password changed successfully')
          setPasswordForm((prev) => ({
            oldPassword: { ...prev.oldPassword, value: '', error: '' },
            newPassword: { ...prev.newPassword, value: '', error: '' },
          }))
        },
        onError: (err) => toast.error(getErrorMessage(err, 'Could not change password')),
      }
    )
  }

  if (error) {
    return (
      <div className="kv-container kv-profile-page">
        <ErrorState message={getErrorMessage(error)} onRetry={() => refetch()} />
      </div>
    )
  }

  return (
    <div className="kv-container kv-profile-page">
      <div className="kv-profile-page__header">
        <div>
          <span className="kv-badge kv-badge--gold">{profile?.type || metaData.userType}</span>
          <h1>My Account & Security</h1>
          <p>{profile?.email || metaData.email}</p>
        </div>
      </div>

      <div className="kv-profile-page__grid">
        <section className="kv-card kv-profile-panel">
          <div className="kv-profile-panel__title">
            <FiUser size={18} />
            <h2>Personal Details</h2>
          </div>
          {isLoading ? (
            <div className="kv-skeleton" style={{ height: 220 }} />
          ) : (
            <PersonalDetailsForm
              key={`${profile?.id || 'profile'}:${profile?.firstName || ''}:${profile?.lastName || ''}:${profile?.mobile || ''}:${profile?.address || ''}`}
              initialProfile={profile}
              isSavingProfile={isSavingProfile}
              onSave={handleProfileSave}
            />
          )}
        </section>

        <section className="kv-card kv-profile-panel">
          <div className="kv-profile-panel__title">
            <FiLock size={18} />
            <h2>Change Password</h2>
          </div>
          <form onSubmit={handlePasswordSave} className="kv-profile-panel__form">
            <CommonFormField
              formData={passwordForm}
              handleChange={(k, v) =>
                setPasswordForm((prev) => ({ ...prev, [k]: { ...prev[k], value: v, error: '' } }))
              }
            />
            <button type="submit" className="kv-btn kv-btn--outline" disabled={isChangingPass}>
              {isChangingPass ? 'Updating...' : 'Update Password'}
            </button>
          </form>
        </section>
      </div>
    </div>
  )
}

export default ProfilePage
