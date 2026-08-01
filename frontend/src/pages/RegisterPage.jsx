import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { useAuth } from '../context/AuthContext';
import { Alert, Field, inputClass } from '../components/ui';

export default function RegisterPage() {
  const { register: registerUser } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState('');
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm();

  const onSubmit = async (values) => {
    setError('');
    try {
      await registerUser(values.fullName, values.email, values.password);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Registration failed');
    }
  };

  return (
    <div className="auth-canvas flex min-h-screen items-center justify-center px-4 py-10">
      <div className="w-full max-w-md panel p-7 shadow-elevated">
        <div className="mb-6 flex items-center gap-3">
          <div className="flex h-9 w-9 items-center justify-center rounded bg-accent text-sm font-bold text-white">
            JM
          </div>
          <div>
            <p className="text-sm font-semibold text-navy-950">Job Match</p>
            <p className="text-2xs text-navy-500">Create workspace account</p>
          </div>
        </div>

        <h2 className="text-xl font-semibold text-navy-950">Register</h2>
        <p className="mt-1 text-sm text-navy-500">Set up access to matching and search tools</p>

        {error && (
          <div className="mt-5">
            <Alert title="Could not register">{error}</Alert>
          </div>
        )}

        <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
          <Field label="Full name" error={errors.fullName?.message}>
            <input className={inputClass(!!errors.fullName)} {...register('fullName', { required: 'Required' })} />
          </Field>
          <Field label="Work email" error={errors.email?.message}>
            <input type="email" className={inputClass(!!errors.email)} {...register('email', { required: 'Required' })} />
          </Field>
          <Field label="Password" hint="Minimum 8 characters" error={errors.password?.message}>
            <input
              type="password"
              className={inputClass(!!errors.password)}
              {...register('password', {
                required: 'Required',
                minLength: { value: 8, message: 'At least 8 characters' },
              })}
            />
          </Field>
          <button type="submit" disabled={isSubmitting} className="btn-primary w-full">
            {isSubmitting ? 'Creating account…' : 'Create account'}
          </button>
        </form>

        <p className="mt-5 text-center text-sm text-navy-500">
          Already registered?{' '}
          <Link to="/login" className="font-semibold text-accent hover:underline">
            Sign in
          </Link>
        </p>
      </div>
    </div>
  );
}
