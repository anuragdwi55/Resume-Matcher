import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { useAuth } from '../context/AuthContext';
import { Alert, Field, inputClass } from '../components/ui';

export default function LoginPage() {
  const { login } = useAuth();
  const navigate = useNavigate();
  const [error, setError] = useState('');
  const {
    register,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm({
    defaultValues: { email: 'demo@jobmatch.local', password: 'password123' },
  });

  const onSubmit = async (values) => {
    setError('');
    try {
      await login(values.email, values.password);
      navigate('/dashboard');
    } catch (err) {
      setError(err.response?.data?.message || 'Invalid credentials');
    }
  };

  return (
    <div className="auth-canvas flex min-h-screen">
      <div className="relative hidden w-[46%] flex-col justify-between p-10 text-white lg:flex">
        <div>
          <div className="flex items-center gap-3">
            <div className="flex h-10 w-10 items-center justify-center rounded bg-accent text-sm font-bold">
              JM
            </div>
            <div>
              <p className="text-lg font-semibold">Job Match</p>
              <p className="text-xs text-navy-300">Enterprise talent matching</p>
            </div>
          </div>
        </div>
        <div className="max-w-md">
          <h1 className="text-3xl font-semibold leading-tight tracking-tight">
            Transparent skill matching for recruiting and career teams
          </h1>
          <p className="mt-4 text-sm leading-relaxed text-navy-200">
            Jaccard similarity, inverted-index search, Trie autocomplete, and Top-K ranking —
            explainable algorithms instead of opaque ML scores.
          </p>
          <ul className="mt-8 space-y-3 text-sm text-navy-200">
            <li className="flex gap-2"><span className="text-accent">●</span> Deterministic match explanations</li>
            <li className="flex gap-2"><span className="text-accent">●</span> PDF ingest with preview before save</li>
            <li className="flex gap-2"><span className="text-accent">●</span> Cache-aware recommendation workflows</li>
          </ul>
        </div>
        <p className="text-2xs text-navy-400">Portfolio / interview demonstration system</p>
      </div>

      <div className="flex flex-1 items-center justify-center bg-surface px-4 py-10">
        <div className="w-full max-w-md">
          <div className="mb-8 lg:hidden">
            <p className="text-xl font-semibold text-navy-950">Job Match</p>
            <p className="text-sm text-navy-500">Sign in to continue</p>
          </div>
          <div className="panel p-7 shadow-elevated">
            <h2 className="text-xl font-semibold text-navy-950">Sign in</h2>
            <p className="mt-1 text-sm text-navy-500">Use your workspace credentials</p>

            {error && (
              <div className="mt-5">
                <Alert title="Authentication failed">{error}</Alert>
              </div>
            )}

            <form onSubmit={handleSubmit(onSubmit)} className="mt-6 space-y-4">
              <Field label="Work email" error={errors.email?.message}>
                <input
                  type="email"
                  autoComplete="email"
                  className={inputClass(!!errors.email)}
                  {...register('email', { required: 'Email is required' })}
                />
              </Field>
              <Field label="Password" error={errors.password?.message}>
                <input
                  type="password"
                  autoComplete="current-password"
                  className={inputClass(!!errors.password)}
                  {...register('password', { required: 'Password is required' })}
                />
              </Field>
              <button type="submit" disabled={isSubmitting} className="btn-primary w-full">
                {isSubmitting ? 'Signing in…' : 'Sign in'}
              </button>
            </form>

            <p className="mt-5 text-center text-sm text-navy-500">
              Need an account?{' '}
              <Link to="/register" className="font-semibold text-accent hover:underline">
                Create one
              </Link>
            </p>
            <div className="mt-5 rounded border border-surface-border bg-surface-muted px-3 py-2 font-mono text-2xs text-navy-500">
              Demo · demo@jobmatch.local / password123
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
