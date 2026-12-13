import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { User, Lock, Save } from 'lucide-react';
import { authApi } from '../api/authApi';
import { extractErrorMessage } from '../api/axiosClient';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';

interface ProfileForm {
  name: string;
}

interface PasswordForm {
  currentPassword: string;
  newPassword: string;
  confirmPassword: string;
}

export function SettingsPage() {
  const { user, setUserState } = useAuth();
  const { showToast } = useToast();
  const [profileError, setProfileError] = useState('');
  const [passwordError, setPasswordError] = useState('');

  const {
    register: registerProfile,
    handleSubmit: handleProfileSubmit,
    formState: { errors: profileErrors, isSubmitting: savingProfile },
  } = useForm<ProfileForm>({
    defaultValues: { name: user?.name ?? '' },
  });

  const {
    register: registerPassword,
    watch,
    reset: resetPasswordForm,
    handleSubmit: handlePasswordSubmit,
    formState: { errors: passwordErrors, isSubmitting: savingPassword },
  } = useForm<PasswordForm>();

  const newPasswordVal = watch('newPassword');

  const onSaveProfile = async (data: ProfileForm) => {
    setProfileError('');
    try {
      const updated = await authApi.updateProfile(data.name.trim());
      setUserState(updated);
      showToast('Profile updated successfully', 'success');
    } catch (err) {
      setProfileError(extractErrorMessage(err, 'Failed to update profile'));
    }
  };

  const onChangePassword = async (data: PasswordForm) => {
    setPasswordError('');
    try {
      await authApi.changePassword(data);
      resetPasswordForm();
      showToast('Password updated successfully', 'success');
    } catch (err) {
      setPasswordError(extractErrorMessage(err, 'Failed to change password'));
    }
  };

  return (
    <div className="max-w-3xl space-y-6">
      <div>
        <h1 className="text-2xl font-bold tracking-tight text-slate-900">Profile & Settings</h1>
        <p className="text-sm text-slate-500">Manage your account details and security settings.</p>
      </div>

      {/* Profile Card */}
      <div className="card p-6 space-y-4">
        <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
            <User className="h-5 w-5" />
          </div>
          <div>
            <h2 className="text-base font-semibold text-slate-900">Profile Information</h2>
            <p className="text-xs text-slate-500">Update your display name</p>
          </div>
        </div>

        {profileError && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {profileError}
          </div>
        )}

        <form onSubmit={handleProfileSubmit(onSaveProfile)} className="space-y-4" noValidate>
          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="profile-name" className="block text-sm font-medium text-slate-700 mb-1">
                Full Name
              </label>
              <input
                id="profile-name"
                type="text"
                className="input-field"
                {...registerProfile('name', {
                  required: 'Name is required',
                  minLength: { value: 2, message: 'Name must be at least 2 characters' },
                })}
              />
              {profileErrors.name && (
                <p className="mt-1 text-xs text-rose-600">{profileErrors.name.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="profile-email" className="block text-sm font-medium text-slate-700 mb-1">
                Email Address
              </label>
              <input
                id="profile-email"
                type="email"
                value={user?.email ?? ''}
                disabled
                className="input-field bg-slate-50 text-slate-500 cursor-not-allowed"
              />
            </div>
          </div>

          <div className="flex justify-end">
            <button type="submit" disabled={savingProfile} className="btn-primary">
              <Save className="h-4 w-4" />
              {savingProfile ? 'Saving...' : 'Save Profile'}
            </button>
          </div>
        </form>
      </div>

      {/* Password Card */}
      <div className="card p-6 space-y-4">
        <div className="flex items-center gap-3 border-b border-slate-100 pb-4">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-50 text-amber-600">
            <Lock className="h-5 w-5" />
          </div>
          <div>
            <h2 className="text-base font-semibold text-slate-900">Change Password</h2>
            <p className="text-xs text-slate-500">Use a strong password of at least 6 characters</p>
          </div>
        </div>

        {passwordError && (
          <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
            {passwordError}
          </div>
        )}

        <form onSubmit={handlePasswordSubmit(onChangePassword)} className="space-y-4" noValidate>
          <div>
            <label htmlFor="current-password" className="block text-sm font-medium text-slate-700 mb-1">
              Current Password
            </label>
            <input
              id="current-password"
              type="password"
              className="input-field"
              {...registerPassword('currentPassword', { required: 'Current password is required' })}
            />
            {passwordErrors.currentPassword && (
              <p className="mt-1 text-xs text-rose-600">{passwordErrors.currentPassword.message}</p>
            )}
          </div>

          <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
            <div>
              <label htmlFor="new-password" className="block text-sm font-medium text-slate-700 mb-1">
                New Password
              </label>
              <input
                id="new-password"
                type="password"
                className="input-field"
                {...registerPassword('newPassword', {
                  required: 'New password is required',
                  minLength: { value: 6, message: 'Minimum 6 characters required' },
                })}
              />
              {passwordErrors.newPassword && (
                <p className="mt-1 text-xs text-rose-600">{passwordErrors.newPassword.message}</p>
              )}
            </div>

            <div>
              <label htmlFor="confirm-new-password" className="block text-sm font-medium text-slate-700 mb-1">
                Confirm New Password
              </label>
              <input
                id="confirm-new-password"
                type="password"
                className="input-field"
                {...registerPassword('confirmPassword', {
                  required: 'Confirmation is required',
                  validate: (v) => v === newPasswordVal || 'Passwords do not match',
                })}
              />
              {passwordErrors.confirmPassword && (
                <p className="mt-1 text-xs text-rose-600">{passwordErrors.confirmPassword.message}</p>
              )}
            </div>
          </div>

          <div className="flex justify-end">
            <button type="submit" disabled={savingPassword} className="btn-primary">
              <Lock className="h-4 w-4" />
              {savingPassword ? 'Updating...' : 'Update Password'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
